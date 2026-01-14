package com.example.s3backup.core.restore;

import com.example.s3backup.core.backup.DiskBlock;
import com.example.s3backup.core.s3Operation.IS3TargetOperations;
import com.example.s3backup.model.GenerationConfig;
import com.example.s3backup.util.JsonUtil;
import com.example.s3backup.util.Md5Util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Command executor for VM restore operations.
 * 
 * <p>This class executes the complete restore workflow for virtual machines, including downloading
 * VMX configuration files, NVRAM files, disk blocks, and verifying MD5 hashes. It restores data from
 * S3 to the local file system.</p>
 * 
 * <p>Restore workflow:</p>
 * <ol>
 *   <li>Open S3 connection</li>
 *   <li>Load generation configuration from S3</li>
 *   <li>Download VMX configuration file to output directory</li>
 *   <li>Download NVRAM file to output directory (if present)</li>
 *   <li>Download all disk blocks to output directory</li>
 *   <li>Verify MD5 hashes for all downloaded data</li>
 * </ol>
 */
public class RestoreCommand {
    private static final Logger logger = LoggerFactory.getLogger(RestoreCommand.class);
    
    /** S3 target operations interface for download operations */
    private final IS3TargetOperations target;

    /**
     * Constructs a RestoreCommand with the specified S3 target.
     * 
     * @param target the S3 target operations interface for downloading data
     */
    public RestoreCommand(IS3TargetOperations target) {
        this.target = target;
    }

    /**
     * Returns the S3 target operations interface.
     * 
     * @return the S3 target
     */
    public IS3TargetOperations getTarget() {
        return target;
    }

    /**
     * Executes the complete restore workflow for a virtual machine.
     * 
     * <p>This method performs the following steps:</p>
     * <ol>
     *   <li>Opens the S3 connection</li>
     *   <li>Loads the generation configuration from S3</li>
     *   <li>Downloads and imports the VMX configuration file</li>
     *   <li>Downloads and restores the NVRAM file (if present)</li>
     *   <li>Downloads all disk blocks to the output directory</li>
     *   <li>Verifies MD5 hashes for all downloaded data</li>
     * </ol>
     * 
     * @param request the restore request containing all necessary parameters
     * @throws Exception if the restore operation fails
     */
    public void actionRestore(RestoreRequest request) throws Exception {
        logger.info("Starting restore for generation: {}", request.getGenerationId());

        // Step 1: Open S3 connection
        target.open();

        // Step 2: Load generation configuration from S3
        GenerationConfig config = loadGenerationConfig(request.getGenerationId());

        // Step 3: Download and import VMX configuration file
        importVmx(request.getVmxKey(), request.getOutputDir());

        // Step 4: Download and restore NVRAM file (if present)
        restoreNvram(request.getNvramKey(), request.getOutputDir());

        // Step 5: Download and verify all disk blocks
        for (DiskBlock block : request.getDiskBlocks()) {
            ResponseInputStream<GetObjectResponse> dump = target.getObject(block.getKey());
            String expectedMd5 = target.getObjectMd5(block.getKey());

            // 修复：使用 BufferedInputStream 包装以支持重复读取
            java.io.BufferedInputStream bufferedStream = new java.io.BufferedInputStream(dump);
            bufferedStream.mark(Integer.MAX_VALUE); // 标记流，支持重置

            // 先验证MD5
            verifyMd5(new ResponseInputStream<>(software.amazon.awssdk.services.s3.model.GetObjectResponse.builder().build(), bufferedStream), expectedMd5);

            // 重置流以供后续读取
            bufferedStream.reset();

            // 再写入文件
            restoreDiskBlock(new ResponseInputStream<>(software.amazon.awssdk.services.s3.model.GetObjectResponse.builder().build(), bufferedStream), block);
        }

        logger.info("Restore completed successfully for generation: {}", request.getGenerationId());
    }

    /**
     * Loads the generation configuration from S3.
     * 
     * @param generationId the generation identifier
     * @return the loaded generation configuration
     * @throws Exception if loading the configuration fails
     */
    private GenerationConfig loadGenerationConfig(String generationId) throws Exception {
        String key = "generations/" + generationId + "/generation-config.json";
        String json = target.getObjectAsString(key);
        return JsonUtil.fromJson(json, GenerationConfig.class);
    }

    /**
     * Downloads the VMX configuration file from S3 and writes it to the output directory.
     * 
     * <p>The VMX file is written to the output directory with its original filename.
     * The directory structure is created if it doesn't exist.</p>
     * 
     * @param vmxKey the S3 key of the VMX configuration file
     * @param outputDir the local output directory
     * @throws Exception if downloading or writing the VMX file fails
     */
    private void importVmx(String vmxKey, String outputDir) throws Exception {
        String vmxContent = target.getObjectAsString(vmxKey);
        Path outputPath = Paths.get(outputDir, Paths.get(vmxKey).getFileName().toString());
        Files.createDirectories(outputPath.getParent());
        Files.write(outputPath, vmxContent.getBytes());
        logger.info("Imported VMX to: {}", outputPath);
    }

    /**
     * Downloads the NVRAM file from S3 and writes it to the output directory.
     * 
     * <p>The NVRAM file is optional. If not specified or empty, this method logs a message
     * and returns without error. The file is downloaded using a buffer to efficiently
     * handle large files.</p>
     * 
     * @param nvramKey the S3 key of the NVRAM file (may be null or empty)
     * @param outputDir the local output directory
     * @throws Exception if downloading or writing the NVRAM file fails
     */
    private void restoreNvram(String nvramKey, String outputDir) throws Exception {
        if (nvramKey == null || nvramKey.isEmpty()) {
            logger.info("No NVRAM file specified, skipping");
            return;
        }
        
        ResponseInputStream<GetObjectResponse> nvram = target.getObject(nvramKey);
        Path outputPath = Paths.get(outputDir, Paths.get(nvramKey).getFileName().toString());
        Files.createDirectories(outputPath.getParent());
        
        try (InputStream is = nvram; 
             FileOutputStream fos = new FileOutputStream(outputPath.toFile())) {
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = is.read(buffer)) != -1) {
                fos.write(buffer, 0, bytesRead);
            }
        }
        
        logger.info("Restored NVRAM to: {}", outputPath);
    }

    /**
     * Downloads a disk block from S3 and writes it to the output path.
     * 
     * <p>The disk block data is read from the input stream and written to the specified
     * output path using a buffer to efficiently handle large blocks. The directory
     * structure is created if it doesn't exist.</p>
     * 
     * @param dump the input stream containing the disk block data
     * @param block the disk block with output path information
     * @throws Exception if reading or writing the disk block fails
     */
    public void restoreDiskBlock(ResponseInputStream<GetObjectResponse> dump, DiskBlock block) throws Exception {
        Path outputPath = Paths.get(block.getOutputPath());
        Files.createDirectories(outputPath.getParent());
        
        try (InputStream is = dump; 
             FileOutputStream fos = new FileOutputStream(outputPath.toFile())) {
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = is.read(buffer)) != -1) {
                fos.write(buffer, 0, bytesRead);
            }
        }
        
        logger.info("Restored disk block to: {}", outputPath);
    }

    /**
     * Verifies the MD5 hash of downloaded data.
     * 
     * <p>This method calculates the MD5 hash of the downloaded data and compares it
     * with the expected hash. If they don't match, an IOException is thrown.
     * If no expected hash is provided, verification is skipped.</p>
     * 
     * @param dump the input stream containing the data to verify
     * @param expectedMd5 the expected MD5 hash (may be null or empty)
     * @throws IOException if the MD5 verification fails
     * @throws Exception if calculating the MD5 fails
     */
    public void verifyMd5(ResponseInputStream<GetObjectResponse> dump, String expectedMd5) throws Exception {
        // 不使用 try-with-resources，避免关闭流
        String actualMd5 = Md5Util.calculateMd5(dump);

        if (expectedMd5 != null && !expectedMd5.isEmpty()) {
            if (!expectedMd5.equals(actualMd5)) {
                throw new IOException(
                    String.format("MD5 mismatch! Expected: %s, Actual: %s",
                        expectedMd5, actualMd5)
                );
            }
            logger.info("MD5 verification passed: {}", actualMd5);
        } else {
            logger.info("MD5 verification skipped (no expected MD5 provided)");
        }
    }
}