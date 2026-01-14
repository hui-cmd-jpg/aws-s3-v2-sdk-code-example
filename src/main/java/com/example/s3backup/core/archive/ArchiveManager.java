package com.example.s3backup.core.archive;

import com.example.s3backup.core.s3Operation.IS3TargetOperations;
import com.example.s3backup.model.GenerationConfig;
import com.example.s3backup.util.JsonUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Manager for archive operations including creation, query, deletion, and copying.
 *
 * <p>This class provides high-level operations for managing backup archives stored in S3.
 * Archives contain generation configurations and represent complete backup points in time.
 * Each archive is stored under the "archives/" prefix in S3.</p>
 */
public class ArchiveManager {
    private static final Logger logger = LoggerFactory.getLogger(ArchiveManager.class);

    /** S3 target operations for storage access */
    private final IS3TargetOperations target;

    /**
     * Constructs an ArchiveManager with the specified S3 target.
     *
     * @param target the S3 target operations for storage access
     */
    public ArchiveManager(IS3TargetOperations target) {
        this.target = target;
    }

    /**
     * Returns the S3 target operations.
     *
     * @return the S3 target
     */
    public IS3TargetOperations getTarget() {
        return target;
    }

    /**
     * Creates a new archive by uploading its generation configuration.
     *
     * <p>This method creates a new archive by uploading the GenerationConfig to S3
     * under the archives/{archiveName}/ directory. The configuration is stored as
     * generation-config.json.</p>
     *
     * @param archiveName the name of the archive to create
     * @param config the generation configuration to store
     * @throws Exception if creating the archive fails
     */
    public void createArchive(String archiveName, GenerationConfig config) throws Exception {
        logger.info("Creating archive: {}", archiveName);

        String configKey = "archives/" + archiveName + "/generation-config.json";
        String json = JsonUtil.toJson(config);
        target.post(configKey, json, "application/json");

        logger.info("Archive created successfully: {}", archiveName);
    }

    /**
     * Queries whether an archive exists.
     *
     * <p>This method checks if the generation-config.json file exists for the specified
     * archive name under the archives/ directory.</p>
     *
     * @param archiveName the name of the archive to query
     * @return true if the archive exists, false otherwise
     * @throws Exception if checking existence fails
     */
    public boolean queryArchive(String archiveName) throws Exception {
        String configKey = "archives/" + archiveName + "/generation-config.json";
        boolean exists = target.doesObjectExist(configKey);

        if (exists) {
            logger.info("Archive exists: {}", archiveName);
        } else {
            logger.info("Archive does not exist: {}", archiveName);
        }

        return exists;
    }

    /**
     * Gets the generation configuration for an archive.
     *
     * <p>This method retrieves and deserializes the generation-config.json file
     * for the specified archive name.</p>
     *
     * @param archiveName the name of the archive
     * @return the generation configuration
     * @throws Exception if retrieving or deserializing the configuration fails
     */
    public GenerationConfig getArchiveConfig(String archiveName) throws Exception {
        String configKey = "archives/" + archiveName + "/generation-config.json";
        String json = target.getObjectAsString(configKey);
        return JsonUtil.fromJson(json, GenerationConfig.class);
    }

    /**
     * Deletes an archive and all its contents.
     *
     * <p>This method deletes the entire archive directory from S3, including all files
     * under the archives/{archiveName}/ prefix.</p>
     *
     * @param archiveName the name of the archive to delete
     * @throws Exception if deletion fails
     */
    public void deleteArchive(String archiveName) throws Exception {
        logger.info("Deleting archive: {}", archiveName);

        String prefix = "archives/" + archiveName + "/";
        target.deleteFolder(prefix);

        logger.info("Archive deleted successfully: {}", archiveName);
    }

    /**
     * Copies an archive to a new location.
     *
     * <p>This method copies only the generation-config.json file from the source archive
     * to the destination archive. Other files are not copied.</p>
     *
     * @param sourceArchiveName the name of the source archive
     * @param destinationArchiveName the name of the destination archive
     * @throws Exception if the copy operation fails
     */
    public void copyArchive(String sourceArchiveName, String destinationArchiveName) throws Exception {
        logger.info("Copying archive from {} to {}", sourceArchiveName, destinationArchiveName);

        String sourcePrefix = "archives/" + sourceArchiveName + "/";
        String destPrefix = "archives/" + destinationArchiveName + "/";

        String sourceConfigKey = sourcePrefix + "generation-config.json";
        String destConfigKey = destPrefix + "generation-config.json";
        target.copyObject(sourceConfigKey, destConfigKey);

        logger.info("Archive copied successfully");
    }
}