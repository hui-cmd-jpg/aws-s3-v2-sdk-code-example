package com.example.s3backup.core.archive;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;

import java.util.ArrayList;
import java.util.List;

/**
 * Manager for archive lifecycle operations including listing, retention policies, and cleanup.
 *
 * <p>This class provides operations for managing the lifecycle of backup archives, including
 * listing all archives, setting retention policies, and cleaning up expired archives based
 * on age.</p>
 */
public class ArchiveLifecycle {
    private static final Logger logger = LoggerFactory.getLogger(ArchiveLifecycle.class);

    /** Archive manager for storage operations */
    private final ArchiveManager archiveManager;

    /**
     * Constructs an ArchiveLifecycle with the specified archive manager.
     *
     * @param archiveManager the archive manager for storage operations
     */
    public ArchiveLifecycle(ArchiveManager archiveManager) {
        this.archiveManager = archiveManager;
    }

    /**
     * Lists all archives in S3.
     *
     * <p>This method lists all objects under the "archives/" prefix and extracts archive names
     * from generation-config.json files. Archive names are extracted from the key path.</p>
     *
     * @return a list of archive names
     * @throws Exception if listing archives fails
     */
    public List<String> listArchives() throws Exception {
        List<String> archiveNames = new ArrayList<>();

        try {
            String prefix = "archives/";
            // List all objects under the archives/ prefix
            ListObjectsV2Response response = ((com.example.s3backup.core.s3Operation.AwsS3Target) archiveManager.getTarget())
                    .getClient()
                    .listObjectsV2(b -> b.bucket(((com.example.s3backup.core.s3Operation.AwsS3Target) archiveManager.getTarget()).getBucketName()).prefix(prefix));

            for (software.amazon.awssdk.services.s3.model.S3Object object : response.contents()) {
                String key = object.key();
                // Extract archive name from generation-config.json files
                if (key.endsWith("generation-config.json")) {
                    String archiveName = key.substring(prefix.length(), key.length() - "generation-config.json".length() - 1);
                    archiveNames.add(archiveName);
                }
            }

            logger.info("Found {} archives", archiveNames.size());
        } catch (Exception e) {
            logger.error("Failed to list archives", e);
        }

        return archiveNames;
    }

    /**
     * Sets a retention policy for an archive.
     *
     * <p>This method is a placeholder for future implementation of S3 lifecycle policies.
     * Currently, it only logs the requested retention period.</p>
     *
     * @param archiveName the name of the archive
     * @param retentionDays the number of days to retain the archive
     */
    public void archiveRetentionPolicy(String archiveName, int retentionDays) {
        logger.info("Setting retention policy for archive {} to {} days", archiveName, retentionDays);
        // Implementation would involve setting S3 lifecycle policies
        // This is a placeholder for future implementation
    }

    /**
     * Cleans up expired archives based on age.
     *
     * <p>This method lists all archives and deletes those whose backup timestamp is older
     * than the specified maximum age. The cutoff time is calculated as:
     * current_time - (maxAgeDays * 24 * 60 * 60 * 1000).</p>
     *
     * @param maxAgeDays the maximum age in days for archives to retain
     * @throws Exception if cleanup operations fail
     */
    public void cleanupExpiredArchives(int maxAgeDays) throws Exception {
        List<String> archives = listArchives();
        // Calculate cutoff time: current time minus max age in milliseconds
        long cutoffTime = System.currentTimeMillis() - (maxAgeDays * 24L * 60L * 60L * 1000L);

        for (String archiveName : archives) {
            try {
                var config = archiveManager.getArchiveConfig(archiveName);
                // Delete archive if its timestamp is older than cutoff
                if (config.getBackupMetadata().getTimestamp() < cutoffTime) {
                    logger.info("Deleting expired archive: {}", archiveName);
                    archiveManager.deleteArchive(archiveName);
                }
            } catch (Exception e) {
                logger.error("Failed to process archive: " + archiveName, e);
            }
        }
    }
}