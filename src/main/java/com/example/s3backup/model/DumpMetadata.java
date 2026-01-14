package com.example.s3backup.model;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Metadata for a disk block dump used in deduplication.
 * 
 * <p>This class encapsulates information about a disk block dump that has been stored
 * in S3. It tracks the MD5 hash for content verification, the storage path, the size,
 * and a reference count for deduplication purposes. When the reference count reaches zero,
 * the dump can be safely deleted.</p>
 */
public class DumpMetadata {
    /** Unique identifier for the dump */
    @JsonProperty("dump-id")
    private String dumpId;

    /** MD5 hash of the dump content for deduplication matching */
    @JsonProperty("md5")
    private String md5;

    /** Number of references to this dump (decrements as generations are deleted) */
    @JsonProperty("reference-count")
    private int referenceCount;

    /** S3 storage path where the dump is stored */
    @JsonProperty("storage-path")
    private String storagePath;

    /** Size of the dump in bytes */
    @JsonProperty("size")
    private long size;

    /**
     * Default constructor creating an empty dump metadata object with reference count of 1.
     */
    public DumpMetadata() {
        this.referenceCount = 1;
    }

    /**
     * Constructs a DumpMetadata with the specified values.
     * 
     * <p>The reference count is automatically initialized to 1.</p>
     * 
     * @param dumpId the unique identifier for the dump
     * @param md5 the MD5 hash of the dump content
     * @param storagePath the S3 storage path where the dump is stored
     * @param size the size of the dump in bytes
     */
    public DumpMetadata(String dumpId, String md5, String storagePath, long size) {
        this.dumpId = dumpId;
        this.md5 = md5;
        this.storagePath = storagePath;
        this.size = size;
        this.referenceCount = 1;
    }

    /**
     * Returns the dump ID.
     * 
     * @return the unique identifier for the dump
     */
    public String getDumpId() {
        return dumpId;
    }

    /**
     * Sets the dump ID.
     * 
     * @param dumpId the unique identifier for the dump
     */
    public void setDumpId(String dumpId) {
        this.dumpId = dumpId;
    }

    /**
     * Returns the MD5 hash.
     * 
     * @return the MD5 hash of the dump content
     */
    public String getMd5() {
        return md5;
    }

    /**
     * Sets the MD5 hash.
     * 
     * @param md5 the MD5 hash of the dump content
     */
    public void setMd5(String md5) {
        this.md5 = md5;
    }

    /**
     * Returns the reference count.
     * 
     * @return the number of references to this dump
     */
    public int getReferenceCount() {
        return referenceCount;
    }

    /**
     * Sets the reference count.
     * 
     * @param referenceCount the number of references to this dump
     */
    public void setReferenceCount(int referenceCount) {
        this.referenceCount = referenceCount;
    }

    /**
     * Returns the storage path.
     * 
     * @return the S3 storage path where the dump is stored
     */
    public String getStoragePath() {
        return storagePath;
    }

    /**
     * Sets the storage path.
     * 
     * @param storagePath the S3 storage path where the dump is stored
     */
    public void setStoragePath(String storagePath) {
        this.storagePath = storagePath;
    }

    /**
     * Returns the size.
     * 
     * @return the size of the dump in bytes
     */
    public long getSize() {
        return size;
    }

    /**
     * Sets the size.
     * 
     * @param size the size of the dump in bytes
     */
    public void setSize(long size) {
        this.size = size;
    }

    /**
     * Increments the reference count by 1.
     */
    public void incrementReference() {
        this.referenceCount++;
    }

    /**
     * Decrements the reference count by 1, but not below 0.
     */
    public void decrementReference() {
        if (this.referenceCount > 0) {
            this.referenceCount--;
        }
    }
}