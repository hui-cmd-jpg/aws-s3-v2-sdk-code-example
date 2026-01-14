package com.example.s3backup.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Metadata for a backup operation.
 * 
 * <p>This class encapsulates information about a backup, including its unique identifier,
 * timestamp, virtual machine name, and current status. The status can be "IN_PROGRESS"
 * while the backup is running and "COMPLETED" when finished successfully.</p>
 */
public class BackupMetadata {
    /** Unique identifier for the backup operation */
    @JsonProperty("backup-id")
    private String backupId;

    /** Timestamp of when the backup was created (milliseconds since epoch) */
    @JsonProperty("timestamp")
    private long timestamp;

    /** Name of the virtual machine being backed up */
    @JsonProperty("vm-name")
    private String vmName;

    /** Current status of the backup: "IN_PROGRESS" or "COMPLETED" */
    @JsonProperty("status")
    private String status;

    /**
     * Default constructor creating an empty backup metadata object.
     */
    public BackupMetadata() {
    }

    /**
     * Constructs a BackupMetadata with the specified backup ID and VM name.
     * 
     * <p>The timestamp is automatically set to the current time and status
     * is initialized to "IN_PROGRESS".</p>
     * 
     * @param backupId the unique identifier for this backup
     * @param vmName the name of the virtual machine being backed up
     */
    public BackupMetadata(String backupId, String vmName) {
        this.backupId = backupId;
        this.vmName = vmName;
        this.timestamp = System.currentTimeMillis();
        this.status = "IN_PROGRESS";
    }

    /**
     * Returns the backup ID.
     * 
     * @return the unique identifier for this backup
     */
    public String getBackupId() {
        return backupId;
    }

    /**
     * Sets the backup ID.
     * 
     * @param backupId the unique identifier for this backup
     */
    public void setBackupId(String backupId) {
        this.backupId = backupId;
    }

    /**
     * Returns the timestamp.
     * 
     * @return the timestamp in milliseconds since epoch
     */
    public long getTimestamp() {
        return timestamp;
    }

    /**
     * Sets the timestamp.
     * 
     * @param timestamp the timestamp in milliseconds since epoch
     */
    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    /**
     * Returns the VM name.
     * 
     * @return the name of the virtual machine
     */
    public String getVmName() {
        return vmName;
    }

    /**
     * Sets the VM name.
     * 
     * @param vmName the name of the virtual machine
     */
    public void setVmName(String vmName) {
        this.vmName = vmName;
    }

    /**
     * Returns the current status.
     * 
     * @return the status ("IN_PROGRESS" or "COMPLETED")
     */
    public String getStatus() {
        return status;
    }

    /**
     * Sets the status.
     * 
     * @param status the status ("IN_PROGRESS" or "COMPLETED")
     */
    public void setStatus(String status) {
        this.status = status;
    }
}