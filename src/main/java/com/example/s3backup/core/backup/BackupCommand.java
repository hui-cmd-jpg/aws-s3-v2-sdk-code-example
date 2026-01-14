package com.example.s3backup.core.backup;

import com.example.s3backup.core.s3Operation.IS3TargetOperations;
import com.example.s3backup.core.s3Operation.ObjectMetadata;
import com.example.s3backup.model.BackupMetadata;
import com.example.s3backup.model.GenerationConfig;
import com.example.s3backup.util.JsonUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;

/**
 * Command executor for VM backup operations.
 * 
 * <p>This class executes the complete backup workflow for virtual machines, including uploading
 * VMX configuration files, NVRAM files, disk blocks, and MD5 verification files to S3.
 * It integrates with the deduplication manager to avoid storing duplicate data blocks.</p>
 * 
 * <p>Backup workflow:</p>
 * <ol>
 *   <li>Open S3 connection</li>
 *   <li>Create backup metadata with initial status</li>
 *   <li>Upload VMX configuration file</li>
 *   <li>Upload NVRAM file (if present)</li>
 *   <li>Process all disk blocks with deduplication</li>
 *   <li>Upload MD5 verification file (if present)</li>
 *   <li>Update backup metadata to COMPLETED status</li>
 *   <li>Upload generation configuration</li>
 * </ol>
 */
public class BackupCommand {
    private static final Logger logger = LoggerFactory.getLogger(BackupCommand.class);
    
    /** S3 target operations interface for upload operations */
    private final IS3TargetOperations target;
    /** Deduplication manager for avoiding duplicate storage of data blocks */
    private final DedupManager dedupManager;
    /** Generation configuration being built during backup */
    private GenerationConfig generationConfig;

    /**
     * Constructs a BackupCommand with the specified S3 target and deduplication manager.
     * 
     * @param target the S3 target operations interface for uploading data
     * @param dedupManager the deduplication manager for avoiding duplicate storage
     */
    public BackupCommand(IS3TargetOperations target, DedupManager dedupManager) {
        this.target = target;
        this.dedupManager = dedupManager;
    }

    /**
     * Executes the complete backup workflow for a virtual machine.
     * 
     * <p>This method performs the following steps:</p>
     * <ol>
     *   <li>Opens the S3 connection</li>
     *   <li>Creates backup metadata with initial IN_PROGRESS status</li>
     *   <li>Initializes the generation configuration</li>
     *   <li>Uploads the VMX configuration file</li>
     *   <li>Uploads the NVRAM file (if specified)</li>
     *   <li>Processes all disk blocks with deduplication</li>
     *   <li>Uploads the MD5 verification file (if specified)</li>
     *   <li>Updates backup metadata to COMPLETED status</li>
     *   <li>Uploads the generation configuration</li>
     * </ol>
     * 
     * @param request the backup request containing all necessary parameters
     * @throws Exception if the backup operation fails
     */
    public void actionBackup(BackupRequest request) throws Exception {
        logger.info("Starting backup for VM: {}", request.getVmName());
        
        // Step 1: Open S3 connection
        target.open();
        
        // Step 2: Create backup metadata
        BackupMetadata backupMetadata = new BackupMetadata(
                request.getBackupId(),
                request.getVmName()
        );
        
        generationConfig = new GenerationConfig(request.getGenerationId(), backupMetadata);
        
        // Step 3: Upload VMX configuration file
        postGenerationProfile(request.getVmxPath(), request.getGenerationId());
        
        // Step 4: Upload NVRAM file (if present)
        postNvram(request.getNvramPath(), request.getGenerationId());
        
        // Step 5: Process all disk blocks with deduplication
        for (DiskBlock block : request.getDiskBlocks()) {
            closePostDump(block, request.getGenerationId());
        }
        
        // Step 6: Upload MD5 verification file (if present)
        if (request.getMd5Path() != null) {
            postMd5(request.getMd5Path(), request.getGenerationId());
        }
        
        // Step 7: Update backup status to COMPLETED
        backupMetadata.setStatus("COMPLETED");
        generationConfig.setBackupMetadata(backupMetadata);
        
        // Step 8: Upload generation configuration
        postGenerationConfig(generationConfig);
        
        logger.info("Backup completed successfully for VM: {}", request.getVmName());
    }

    /**
     * Uploads the VMX configuration file to S3.
     * 
     * <p>The VMX file is uploaded to the generations/{generationId}/config/ directory
     * with content type "text/vmx". The file path is recorded in the generation config.</p>
     * 
     * @param vmxPath the local path to the VMX configuration file
     * @param generationId the generation identifier for the backup
     * @throws Exception if reading or uploading the VMX file fails
     */
    private void postGenerationProfile(String vmxPath, String generationId) throws Exception {
        String key = "generations/" + generationId + "/config/" + new File(vmxPath).getName();
        String vmxContent = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(vmxPath)));
        target.post(key, vmxContent, "text/vmx");
        generationConfig.addConfigFile(key);
        logger.info("Uploaded VMX profile: {}", key);
    }

    /**
     * Uploads the NVRAM file to S3.
     * 
     * <p>The NVRAM file is optional. If not specified or empty, this method logs a message
     * and returns without error. The file is uploaded to the generations/{generationId}/config/
     * directory with content type "application/octet-stream". The MD5 hash is calculated
     * and included in the metadata.</p>
     * 
     * @param nvramPath the local path to the NVRAM file (may be null or empty)
     * @param generationId the generation identifier for the backup
     * @throws Exception if reading or uploading the NVRAM file fails
     */
    private void postNvram(String nvramPath, String generationId) throws Exception {
        if (nvramPath == null || nvramPath.isEmpty()) {
            logger.info("No NVRAM file specified, skipping");
            return;
        }
        
        String key = "generations/" + generationId + "/config/" + new File(nvramPath).getName();
        File nvramFile = new File(nvramPath);
        
        try (InputStream is = new FileInputStream(nvramFile)) {
            String md5 = com.example.s3backup.util.Md5Util.calculateMd5(nvramFile);
            ObjectMetadata metadata = ObjectMetadata.builder()
                    .contentLength(nvramFile.length())
                    .contentType("application/octet-stream")
                    .contentMD5(md5)
                    .build();
            target.post(key, is, metadata);
        }
        
        generationConfig.addConfigFile(key);
        logger.info("Uploaded NVRAM file: {}", key);
    }

    /**
     * Processes a disk block with deduplication and uploads to S3.
     * 
     * <p>This method reads the disk block file, calculates its MD5 hash, and uses the
     * deduplication manager to either upload it as new data or reference an existing
     * duplicate. The actual S3 key used (which may differ from the requested key due to
     * deduplication) is recorded in the generation config.</p>
     * 
     * @param block the disk block to process
     * @param generationId the generation identifier for the backup
     * @throws Exception if processing or uploading the disk block fails
     */
    public void closePostDump(DiskBlock block, String generationId) throws Exception {
        String dumpKey = "generations/" + generationId + "/dumps/" + block.getDumpId();
        File dumpFile = new File(block.getFilePath());
        
        String md5 = com.example.s3backup.util.Md5Util.calculateMd5(dumpFile);
        String actualKey;
        
        try (InputStream is = new FileInputStream(dumpFile)) {
            actualKey = dedupManager.dedupDump(dumpKey, is, dumpFile.length(), md5);
        }
        
        if (!actualKey.equals(dumpKey)) {
            logger.info("Dedup: Using existing dump at {} instead of {}", actualKey, dumpKey);
        }
        
        generationConfig.addFile(actualKey);
        
        logger.info("Processed disk block: {}", block.getDumpId());
    }

    /**
     * Uploads the MD5 verification file to S3.
     * 
     * <p>The MD5 file contains hash values for verifying data integrity.
     * It is uploaded to the generations/{generationId}/md5/ directory with
     * content type "text/plain". The MD5 hash of the file itself is calculated
     * and included in the metadata.</p>
     * 
     * @param md5Path the local path to the MD5 verification file
     * @param generationId the generation identifier for the backup
     * @throws Exception if reading or uploading the MD5 file fails
     */
    private void postMd5(String md5Path, String generationId) throws Exception {
        String key = "generations/" + generationId + "/md5/" + new File(md5Path).getName();
        File md5File = new File(md5Path);
        
        try (InputStream is = new FileInputStream(md5File)) {
            String md5 = com.example.s3backup.util.Md5Util.calculateMd5(md5File);
            ObjectMetadata metadata = ObjectMetadata.builder()
                    .contentLength(md5File.length())
                    .contentType("text/plain")
                    .contentMD5(md5)
                    .build();
            target.post(key, is, metadata);
        }
        
        generationConfig.addFile(key);
        logger.info("Uploaded MD5 file: {}", key);
    }

    /**
     * Uploads the generation configuration to S3.
     * 
     * <p>The generation config contains metadata about the backup including the backup ID,
     * timestamp, VM name, status, and lists of all files uploaded. It is serialized to JSON
     * and uploaded to generations/{generationId}/generation-config.json with content type
     * "application/json".</p>
     * 
     * @param config the generation configuration to upload
     * @throws Exception if serializing or uploading the configuration fails
     */
    private void postGenerationConfig(GenerationConfig config) throws Exception {
        String key = "generations/" + config.getGenerationId() + "/generation-config.json";
        String json = JsonUtil.toJson(config);
        target.post(key, json, "application/json");
        logger.info("Uploaded generation config: {}", key);
    }
}