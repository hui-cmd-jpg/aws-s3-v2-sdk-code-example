package com.example.s3backup.core.restore;

import com.example.s3backup.core.backup.DiskBlock;
import java.util.List;
import java.util.ArrayList;

/**
 * Request object encapsulating all parameters for a VM restore operation.
 *
 * <p>This class contains all the information needed to perform a restore, including
 * the generation ID, S3 keys for configuration files, output directory, and the list
 * of disk blocks to restore.</p>
 */
public class RestoreRequest {
    /** Generation identifier for the restore (e.g., "gen-001", "gen-002") */
    private String generationId;
    /** S3 key of the VMX configuration file */
    private String vmxKey;
    /** S3 key of the NVRAM file (may be null if not present) */
    private String nvramKey;
    /** Local output directory where restored files will be written */
    private String outputDir;
    /** List of disk blocks to restore (default: empty) */
    private List<DiskBlock> diskBlocks;

    /**
     * Default constructor creating an empty restore request with an empty disk block list.
     */
    public RestoreRequest() {
        this.diskBlocks = new ArrayList<>();
    }

    /**
     * Constructs a restore request with the specified generation ID and output directory.
     *
     * <p>The disk blocks list is initialized as empty.</p>
     *
     * @param generationId the generation identifier for the restore
     * @param outputDir the local output directory for restored files
     */
    public RestoreRequest(String generationId, String outputDir) {
        this();
        this.generationId = generationId;
        this.outputDir = outputDir;
    }

    /**
     * Returns the generation ID.
     *
     * @return the generation identifier for the restore
     */
    public String getGenerationId() {
        return generationId;
    }

    /**
     * Sets the generation ID.
     *
     * @param generationId the generation identifier for the restore
     */
    public void setGenerationId(String generationId) {
        this.generationId = generationId;
    }

    /**
     * Returns the VMX key.
     *
     * @return the S3 key of the VMX configuration file
     */
    public String getVmxKey() {
        return vmxKey;
    }

    /**
     * Sets the VMX key.
     *
     * @param vmxKey the S3 key of the VMX configuration file
     */
    public void setVmxKey(String vmxKey) {
        this.vmxKey = vmxKey;
    }

    /**
     * Returns the NVRAM key.
     *
     * @return the S3 key of the NVRAM file, or null if not specified
     */
    public String getNvramKey() {
        return nvramKey;
    }

    /**
     * Sets the NVRAM key.
     *
     * @param nvramKey the S3 key of the NVRAM file (may be null)
     */
    public void setNvramKey(String nvramKey) {
        this.nvramKey = nvramKey;
    }

    /**
     * Returns the output directory.
     *
     * @return the local output directory for restored files
     */
    public String getOutputDir() {
        return outputDir;
    }

    /**
     * Sets the output directory.
     *
     * @param outputDir the local output directory for restored files
     */
    public void setOutputDir(String outputDir) {
        this.outputDir = outputDir;
    }

    /**
     * Returns the list of disk blocks.
     *
     * @return the list of disk blocks to restore
     */
    public java.util.List<DiskBlock> getDiskBlocks() {
        return diskBlocks;
    }

    /**
     * Sets the list of disk blocks.
     *
     * @param diskBlocks the list of disk blocks to restore
     */
    public void setDiskBlocks(java.util.List<DiskBlock> diskBlocks) {
        this.diskBlocks = diskBlocks;
    }
}