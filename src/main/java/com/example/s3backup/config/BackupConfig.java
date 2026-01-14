package com.example.s3backup.config;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Configuration class for backup operations.
 * 
 * <p>This class encapsulates all parameters that control backup behavior, including
 * chunk size for disk block processing, retry logic for failed operations, and thread pool size
 * for parallel processing.</p>
 */
public class BackupConfig {
    @JsonProperty("chunk-size")
    /** Size of each disk block chunk in bytes (default: 8388608 = 8MB) */
    private int chunkSize = 8388608;

    @JsonProperty("max-retries")
    /** Maximum number of retry attempts for failed operations (default: 3) */
    private int maxRetries = 3;

    @JsonProperty("thread-pool-size")
    /** Number of threads in the thread pool for concurrent backup/restore operations (default: 10) */
    private int threadPoolSize = 10;

    /**
     * Default constructor with all configuration values set to their defaults.
     */
    public BackupConfig() {
    }

    /**
     * Returns the chunk size for disk block processing.
     * 
     * @return the chunk size in bytes
     */
    public int getChunkSize() {
        return chunkSize;
    }

    /**
     * Sets the chunk size for disk block processing.
     * 
     * @param chunkSize the chunk size in bytes
     */
    public void setChunkSize(int chunkSize) {
        this.chunkSize = chunkSize;
    }

    /**
     * Returns the maximum number of retry attempts.
     * 
     * @return the maximum retry count
     */
    public int getMaxRetries() {
        return maxRetries;
    }

    /**
     * Sets the maximum number of retry attempts.
     * 
     * @param maxRetries the maximum retry count
     */
    public void setMaxRetries(int maxRetries) {
        this.maxRetries = maxRetries;
    }

    /**
     * Returns the thread pool size for concurrent operations.
     * 
     * @return the thread pool size
     */
    public int getThreadPoolSize() {
        return threadPoolSize;
    }

    /**
     * Sets the thread pool size for concurrent operations.
     * 
     * @param threadPoolSize the thread pool size
     */
    public void setThreadPoolSize(int threadPoolSize) {
        this.threadPoolSize = threadPoolSize;
    }
}