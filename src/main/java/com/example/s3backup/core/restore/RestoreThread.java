package com.example.s3backup.core.restore;

import com.example.s3backup.core.backup.DiskBlock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

/**
 * Worker thread for restoring a single disk block.
 *
 * <p>This class implements Runnable and is designed to be executed in a thread pool.
 * Each instance is responsible for downloading a single disk block from S3, writing it
 * to the local file system, and verifying its MD5 hash.</p>
 *
 * <p>The restore workflow for a single block:</p>
 * <ol>
 *   <li>Download the disk block from S3</li>
 *   <li>Write the block data to the local output path</li>
 *   <li>Calculate and verify the MD5 hash</li>
 * </ol>
 */
public class RestoreThread implements Runnable {
    private static final Logger logger = LoggerFactory.getLogger(RestoreThread.class);

    /** The disk block to restore */
    private final DiskBlock block;
    /** The restore command providing S3 access and restore methods */
    private final RestoreCommand restoreCommand;

    /**
     * Constructs a RestoreThread for the specified disk block.
     *
     * @param block the disk block to restore
     * @param restoreCommand the restore command providing S3 access
     */
    public RestoreThread(DiskBlock block, RestoreCommand restoreCommand) {
        this.block = block;
        this.restoreCommand = restoreCommand;
    }

    /**
     * Executes the restore workflow for a single disk block.
     *
     * <p>This method performs the following steps:</p>
     * <ol>
     *   <li>Downloads the disk block data from S3 using the block's key</li>
     *   <li>Writes the downloaded data to the local output path</li>
     *   <li>Retrieves the expected MD5 hash from S3 metadata</li>
     *   <li>Verifies the downloaded data matches the expected MD5 hash</li>
     * </ol>
     *
     * <p>If any step fails, a RuntimeException is thrown with details of the failure.</p>
     *
     * @throws RuntimeException if the restore operation fails
     */
    @Override
    public void run() {
        try {
            // Step 1: Download the disk block from S3
            ResponseInputStream<GetObjectResponse> dump = restoreCommand.getTarget().getObject(block.getKey());
            // Step 2: Write the block data to local file
            restoreCommand.restoreDiskBlock(dump, block);

            // Step 3: Get expected MD5 from S3
            String expectedMd5 = restoreCommand.getTarget().getObjectMd5(block.getKey());
            // Step 4: Verify MD5 hash
            restoreCommand.verifyMd5(dump, expectedMd5);

            logger.info("Successfully restored block: {}", block.getKey());
        } catch (Exception e) {
            logger.error("Failed to restore block: " + block.getKey(), e);
            throw new RuntimeException("Failed to restore block: " + block.getKey(), e);
        }
    }
}