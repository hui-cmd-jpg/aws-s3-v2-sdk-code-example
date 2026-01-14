package com.example.s3backup.core.backup;

import java.util.List;

/**
 * Request object encapsulating all parameters for a VM backup operation.
 * 
 * <p>This class contains all the information needed to perform a backup, including
 * backup identifiers, VM configuration file paths, disk blocks to backup, and optional
 * verification files.</p>
 */
public class BackupRequest {
    /** Unique identifier for this backup operation */
    private String backupId;
    /** Name of the virtual machine being backed up */
    private String vmName;
    /** Generation identifier for this backup (e.g., "gen-001", "gen-002") */
    private String generationId;
    /** Local file path to the VMX configuration file */
    private String vmxPath;
    /** Local file path to the NVRAM file (optional, may be null) */
    private String nvramPath;
    /** Local file path to the MD5 verification file (optional, may be null) */
    private String md5Path;
    /** List of disk blocks to backup */
    private List<DiskBlock> diskBlocks;

    /**
     * Default constructor creating an empty backup request.
     */
    public BackupRequest() {
    }

    /**
     * Constructs a backup request with the essential identifiers.
     * 
     * @param backupId the unique identifier for this backup operation
     * @param vmName the name of the virtual machine being backed up
     * @param generationId the generation identifier for this backup
     */
    public BackupRequest(String backupId, String vmName, String generationId) {
        this.backupId = backupId;
        this.vmName = vmName;
        this.generationId = generationId;
    }

    /**
     * Returns the backup ID.
     * 
     * @return the unique identifier for this backup operation
     */
    public String getBackupId() {
        return backupId;
    }

    /**
     * Sets the backup ID.
     * 
     * @param backupId the unique identifier for this backup operation
     */
    public void setBackupId(String backupId) {
        this.backupId = backupId;
    }

    /**
     * Returns the VM name.
     * 
     * @return the name of the virtual machine being backed up
     */
    public String getVmName() {
        return vmName;
    }

    /**
     * Sets the VM name.
     * 
     * @param vmName the name of the virtual machine being backed up
     */
    public void setVmName(String vmName) {
        this.vmName = vmName;
    }

    /**
     * Returns the generation ID.
     * 
     * @return the generation identifier for this backup
     */
    public String getGenerationId() {
        return generationId;
    }

    /**
     * Sets the generation ID.
     * 
     * @param generationId the generation identifier for this backup
     */
    public void setGenerationId(String generationId) {
        this.generationId = generationId;
    }

    /**
     * Returns the VMX file path.
     * 
     * @return the local file path to the VMX configuration file
     */
    public String getVmxPath() {
        return vmxPath;
    }

    /**
     * Sets the VMX file path.
     * 
     * @param vmxPath the local file path to the VMX configuration file
     */
    public void setVmxPath(String vmxPath) {
        this.vmxPath = vmxPath;
    }

    /**
     * Returns the NVRAM file path.
     * 
     * @return the local file path to the NVRAM file, or null if not specified
     */
    public String getNvramPath() {
        return nvramPath;
    }

    /**
     * Sets the NVRAM file path.
     * 
     * @param nvramPath the local file path to the NVRAM file (may be null)
     */
    public void setNvramPath(String nvramPath) {
        this.nvramPath = nvramPath;
    }

    /**
     * Returns the MD5 file path.
     * 
     * @return the local file path to the MD5 verification file, or null if not specified
     */
    public String getMd5Path() {
        return md5Path;
    }

    /**
     * Sets the MD5 file path.
     * 
     * @param md5Path the local file path to the MD5 verification file (may be null)
     */
    public void setMd5Path(String md5Path) {
        this.md5Path = md5Path;
    }

    /**
     * Returns the list of disk blocks to backup.
     * 
     * @return the list of disk blocks
     */
    public List<DiskBlock> getDiskBlocks() {
        return diskBlocks;
    }

    /**
     * Sets the list of disk blocks to backup.
     * 
     * @param diskBlocks the list of disk blocks
     */
    public void setDiskBlocks(List<DiskBlock> diskBlocks) {
        this.diskBlocks = diskBlocks;
    }
}