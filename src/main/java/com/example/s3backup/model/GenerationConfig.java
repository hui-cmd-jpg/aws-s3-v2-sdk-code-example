package com.example.s3backup.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.List;

/**
 * Configuration for a backup generation.
 * 
 * <p>This class encapsulates all information about a backup generation, including its
 * identifier, backup metadata, list of data files, and configuration files. A generation
 * represents a complete backup point-in-time snapshot of a virtual machine.</p>
 */
public class GenerationConfig {
    /** Unique identifier for this generation (e.g., "gen-001", "gen-002") */
    @JsonProperty("generation-id")
    private String generationId;

    /** Metadata about the backup operation */
    @JsonProperty("backup-metadata")
    private BackupMetadata backupMetadata;

    /** List of data file S3 keys included in this generation (default: empty) */
    @JsonProperty("file-list")
    private List<String> fileList;

    /** List of configuration file S3 keys included in this generation (default: empty) */
    @JsonProperty("config-files")
    private List<String> configFiles;

    /**
     * Default constructor creating an empty generation configuration with empty lists.
     */
    public GenerationConfig() {
        this.fileList = new ArrayList<>();
        this.configFiles = new ArrayList<>();
    }

    /**
     * Constructs a GenerationConfig with the specified generation ID and backup metadata.
     * 
     * @param generationId the unique identifier for this generation
     * @param backupMetadata the metadata about the backup operation
     */
    public GenerationConfig(String generationId, BackupMetadata backupMetadata) {
        this();
        this.generationId = generationId;
        this.backupMetadata = backupMetadata;
    }

    /**
     * Returns the generation ID.
     * 
     * @return the unique identifier for this generation
     */
    public String getGenerationId() {
        return generationId;
    }

    /**
     * Sets the generation ID.
     * 
     * @param generationId the unique identifier for this generation
     */
    public void setGenerationId(String generationId) {
        this.generationId = generationId;
    }

    /**
     * Returns the backup metadata.
     * 
     * @return the metadata about the backup operation
     */
    public BackupMetadata getBackupMetadata() {
        return backupMetadata;
    }

    /**
     * Sets the backup metadata.
     * 
     * @param backupMetadata the metadata about the backup operation
     */
    public void setBackupMetadata(BackupMetadata backupMetadata) {
        this.backupMetadata = backupMetadata;
    }

    /**
     * Returns the list of data files.
     * 
     * @return the list of S3 keys for data files in this generation
     */
    public List<String> getFileList() {
        return fileList;
    }

    /**
     * Sets the list of data files.
     * 
     * @param fileList the list of S3 keys for data files in this generation
     */
    public void setFileList(List<String> fileList) {
        this.fileList = fileList;
    }

    /**
     * Adds a file to the file list.
     * 
     * @param filePath the S3 key of the file to add
     */
    public void addFile(String filePath) {
        this.fileList.add(filePath);
    }

    /**
     * Returns the list of configuration files.
     * 
     * @return the list of S3 keys for configuration files in this generation
     */
    public List<String> getConfigFiles() {
        return configFiles;
    }

    /**
     * Sets the list of configuration files.
     * 
     * @param configFiles the list of S3 keys for configuration files in this generation
     */
    public void setConfigFiles(List<String> configFiles) {
        this.configFiles = configFiles;
    }

    /**
     * Adds a configuration file to the configuration file list.
     * 
     * @param configPath the S3 key of the configuration file to add
     */
    public void addConfigFile(String configPath) {
        this.configFiles.add(configPath);
    }
}