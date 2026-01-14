package com.example.s3backup.core.restore;

import com.example.s3backup.config.BackupConfig;
import com.example.s3backup.core.backup.DiskBlock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

/**
 * Concurrent processor for restore operations using a thread pool.
 * 
 * <p>This class manages parallel execution of restore tasks for multiple disk blocks.
 * It uses a fixed-size thread pool to process disk blocks concurrently, improving
 * restore performance for large virtual machines with many disk blocks.</p>
 * 
 * <p>The processor tracks all submitted tasks and provides methods to wait for
 * completion and gracefully shut down the thread pool.</p>
 */
public class RestoreProcessor {
    private static final Logger logger = LoggerFactory.getLogger(RestoreProcessor.class);
    
    /** The restore command that performs the actual restore operations */
    private final RestoreCommand restoreCommand;
    /** Thread pool for concurrent restore execution */
    private final ExecutorService executorService;
    /** List of futures representing submitted restore tasks */
    private final List<Future<RestoreResult>> futures;

    /**
     * Constructs a RestoreProcessor with the specified restore command and configuration.
     * 
     * @param restoreCommand the restore command that performs actual restore operations
     * @param backupConfig the backup configuration containing thread pool size
     */
    public RestoreProcessor(RestoreCommand restoreCommand, BackupConfig backupConfig) {
        this.restoreCommand = restoreCommand;
        this.executorService = Executors.newFixedThreadPool(backupConfig.getThreadPoolSize());
        this.futures = new ArrayList<>();
    }

    /**
     * Submits restore tasks for all disk blocks to the thread pool.
     * 
     * <p>Each disk block is submitted as a separate RestoreThread for concurrent execution.
     * Tasks are tracked in the futures list for later completion monitoring.</p>
     * 
     * @param blocks the list of disk blocks to restore
     */
    public void processRestore(List<DiskBlock> blocks) {
        for (DiskBlock block : blocks) {
            RestoreThread thread = new RestoreThread(block, restoreCommand);
            Future<RestoreResult> future = (Future<RestoreResult>) executorService.submit(thread);
            futures.add(future);
        }
    }

    /**
     * Waits for all submitted restore tasks to complete and collects results.
     * 
     * <p>This method blocks until all futures complete or an error occurs.
     * If interrupted, it attempts to preserve the interrupt status.</p>
     * 
     * @return a list of RestoreResult objects containing the outcome of each task
     */
    public List<RestoreResult> waitForCompletion() {
        List<RestoreResult> results = new ArrayList<>();
        for (Future<RestoreResult> future : futures) {
            try {
                results.add(future.get());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                logger.error("Restore interrupted", e);
            } catch (ExecutionException e) {
                logger.error("Restore execution failed", e);
            }
        }
        return results;
    }

    /**
     * Gracefully shuts down the thread pool.
     * 
     * <p>This method initiates an orderly shutdown, waiting up to 60 seconds for
     * tasks to complete. If tasks do not complete within the timeout, the thread pool
     * is forcibly shut down. If interrupted during shutdown, the thread pool is
     * immediately shut down and the interrupt status is restored.</p>
     */
    public void shutdown() {
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(60, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Result object encapsulating the outcome of a single restore task.
     * 
     * <p>This class contains information about whether a disk block restore succeeded
     * or failed, and any error message if it failed.</p>
     */
    public static class RestoreResult {
        /** The S3 key of the disk block that was restored */
        private final String key;
        /** Whether the restore succeeded (true) or failed (false) */
        private final boolean success;
        /** Error message if the restore failed, null if successful */
        private final String errorMessage;

        /**
         * Constructs a RestoreResult with the specified outcome.
         * 
         * @param key the S3 key of the disk block
         * @param success true if the restore succeeded, false otherwise
         * @param errorMessage error message if failed, null if successful
         */
        public RestoreResult(String key, boolean success, String errorMessage) {
            this.key = key;
            this.success = success;
            this.errorMessage = errorMessage;
        }

        /**
         * Returns the S3 key.
         * 
         * @return the S3 key of the disk block
         */
        public String getKey() {
            return key;
        }

        /**
         * Returns whether the restore succeeded.
         * 
         * @return true if the restore succeeded, false otherwise
         */
        public boolean isSuccess() {
            return success;
        }

        /**
         * Returns the error message.
         * 
         * @return the error message if the restore failed, null if successful
         */
        public String getErrorMessage() {
            return errorMessage;
        }
    }
}