package com.example.s3backup.core.backup;

/**
 * DiskBlock represents a block of virtual disk data during backup and restore operations.
 * 
 * <p>This is a custom model class defined in this project (NOT from AWS SDK or any third-party library).
 * It encapsulates information about a chunk of virtual disk data that needs to be backed up or restored.</p>
 * 
 * <p><b>Usage Example (Backup):</b></p>
 * <pre>
 * // Create a disk block representing 8MB of data starting at offset 0
 * DiskBlock block = new DiskBlock("block-001", "/path/to/disk-block-001.bin", 0, 8388608);
 * </pre>
 * 
 * <p><b>Usage Example (Restore):</b></p>
 * <pre>
 * // Create a disk block for restore with S3 key and output path
 * DiskBlock block = new DiskBlock("generations/gen-001/dumps/block-001", "/restore/output/block-001.bin");
 * </pre>
 */
public class DiskBlock {
    /** Unique identifier for this disk block dump */
    private String dumpId;
    
    /** Local file path of the disk block data (for backup) */
    private String filePath;
    
    /** S3 key for restore operations (for restore) */
    private String s3Key;
    
    /** Output path for restore operations (for restore) */
    private String outputPath;
    
    /** Byte offset where this block starts in the virtual disk */
    private long offset;
    
    /** Size of the disk block in bytes */
    private long size;

    public DiskBlock() {
    }

    /**
     * Constructor for backup operations
     */
    public DiskBlock(String dumpId, String filePath, long offset, long size) {
        this.dumpId = dumpId;
        this.filePath = filePath;
        this.offset = offset;
        this.size = size;
    }

    /**
     * Constructor for restore operations
     */
    public DiskBlock(String s3Key, String outputPath) {
        this.s3Key = s3Key;
        this.outputPath = outputPath;
    }

    /**
     * Returns the dump ID.
     *
     * @return the unique identifier for this disk block
     */
    public String getDumpId() {
        return dumpId;
    }

    /**
     * Sets the dump ID.
     *
     * @param dumpId the unique identifier for this disk block
     */
    public void setDumpId(String dumpId) {
        this.dumpId = dumpId;
    }

    /**
     * Returns the file path.
     *
     * @return the local file path of the disk block data
     */
    public String getFilePath() {
        return filePath;
    }

    /**
     * Sets the file path.
     *
     * @param filePath the local file path of the disk block data
     */
    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    /**
     * Returns the offset.
     *
     * @return the byte offset where this block starts in the virtual disk
     */
    public long getOffset() {
        return offset;
    }

    /**
     * Sets the offset.
     *
     * @param offset the byte offset where this block starts in the virtual disk
     */
    public void setOffset(long offset) {
        this.offset = offset;
    }

    /**
     * Returns the size.
     *
     * @return the size of the disk block in bytes
     */
    public long getSize() {
        return size;
    }

    /**
     * Sets the size.
     *
     * @param size the size of the disk block in bytes
     */
    public void setSize(long size) {
        this.size = size;
    }

    /**
     * Returns the S3 key.
     *
     * @return the S3 key for restore operations
     */
    public String getS3Key() {
        return s3Key;
    }

    /**
     * Sets the S3 key.
     *
     * @param s3Key the S3 key for restore operations
     */
    public void setS3Key(String s3Key) {
        this.s3Key = s3Key;
    }

    /**
     * Returns the output path.
     *
     * @return the output path for restore operations
     */
    public String getOutputPath() {
        return outputPath;
    }

    /**
     * Sets the output path.
     *
     * @param outputPath the output path for restore operations
     */
    public void setOutputPath(String outputPath) {
        this.outputPath = outputPath;
    }

    /**
     * Returns the appropriate key for the current operation.
     *
     * <p>This method returns s3Key for restore operations, or dumpId for backup operations.
     * It provides a unified interface for accessing the key regardless of operation type.</p>
     *
     * @return the S3 key for restore or dump ID for backup
     */
    public String getKey() {
        // For restore operations, return s3Key; for backup operations, return dumpId
        return s3Key != null ? s3Key : dumpId;
    }
}