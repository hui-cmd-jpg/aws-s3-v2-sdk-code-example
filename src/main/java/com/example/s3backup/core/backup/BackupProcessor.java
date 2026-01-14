package com.example.s3backup.core.backup;

import com.example.s3backup.config.BackupConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

/**
 * Concurrent processor for backup operations using a thread pool.
 * 
 * <p>This class manages parallel execution of backup tasks for multiple disk blocks.
 * It uses a fixed-size thread pool to process disk blocks concurrently, improving
 * backup performance for large virtual machines with many disk blocks.</p>
 * 
 * <p>The processor tracks all submitted tasks and provides methods to wait for
 * completion and gracefully shut down the thread pool.</p>
 */
public class BackupProcessor {
    private static final Logger logger = LoggerFactory.getLogger(BackupProcessor.class);
    
    /** The backup command that performs the actual backup operations */
    private final BackupCommand backupCommand;
    /** Thread pool for concurrent backup execution */
    private final ExecutorService executorService;
    /** List of futures representing submitted backup tasks */
    private final List<Future<BackupResult>> futures;

    /**
     * Constructs a BackupProcessor with the specified backup command and configuration.
     * 
     * @param backupCommand the backup command that performs actual backup operations
     * @param backupConfig the backup configuration containing thread pool size
     */
    public BackupProcessor(BackupCommand backupCommand, BackupConfig backupConfig) {
        this.backupCommand = backupCommand;
        this.executorService = Executors.newFixedThreadPool(backupConfig.getThreadPoolSize());
        this.futures = new ArrayList<>();
    }

    /**
     * Submits backup tasks for all disk blocks to the thread pool.
     * 
     * <p>Each disk block is submitted as a separate task for concurrent execution.
     * Tasks are tracked in the futures list for later completion monitoring.</p>
     * 
     * @param blocks the list of disk blocks to backup
     */
    public void processBackup(List<DiskBlock> blocks) {
        for (DiskBlock block : blocks) {
            Future<BackupResult> future = executorService.submit(() -> {
                try {
                    backupCommand.closePostDump(block, "backup");
                    return new BackupResult(block.getDumpId(), true, null);
                } catch (Exception e) {
                    logger.error("Failed to backup block: " + block.getDumpId(), e);
                    return new BackupResult(block.getDumpId(), false, e.getMessage());
                }
            });
            futures.add(future);
        }
    }

    /**
     * Waits for all submitted backup tasks to complete and collects results.
     * 
     * <p>This method blocks until all futures complete or an error occurs.
     * If interrupted, it attempts to preserve the interrupt status.</p>
     * 
     * @return a list of BackupResult objects containing the outcome of each task
     */
    public List<BackupResult> waitForCompletion() {
        List<BackupResult> results = new ArrayList<>();
        for (Future<BackupResult> future : futures) {
            try {
                results.add(future.get());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                logger.error("Backup interrupted", e);
            } catch (ExecutionException e) {
                logger.error("Backup execution failed", e);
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
     * Result object encapsulating the outcome of a single backup task.
     * 
     * <p>This class contains information about whether a disk block backup succeeded
     * or failed, and any error message if it failed.</p>
     */
    public static class BackupResult {
        /** The dump ID of the disk block that was backed up */
        private final String dumpId;
        /** Whether the backup succeeded (true) or failed (false) */
        private final boolean success;
        /** Error message if the backup failed, null if successful */
        private final String errorMessage;

        /**
         * Constructs a BackupResult with the specified outcome.
         * 
         * @param dumpId the dump ID of the disk block
         * @param success true if the backup succeeded, false otherwise
         * @param errorMessage error message if failed, null if successful
         */
        public BackupResult(String dumpId, boolean success, String errorMessage) {
            this.dumpId = dumpId;
            this.success = success;
            this.errorMessage = errorMessage;
        }

        /**
         * Returns the dump ID.
         * 
         * @return the dump ID of the disk block
         */
        public String getDumpId() {
            return dumpId;
        }

        /**
         * Returns whether the backup succeeded.
         * 
         * @return true if the backup succeeded, false otherwise
         */
        public boolean isSuccess() {
            return success;
        }

        /**
         * Returns the error message.
         * 
         * @return the error message if the backup failed, null if successful
         */
        public String getErrorMessage() {
            return errorMessage;
        }
    }
}