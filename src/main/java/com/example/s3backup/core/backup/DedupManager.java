package com.example.s3backup.core.backup;

import com.example.s3backup.core.s3Operation.IS3TargetOperations;
import com.example.s3backup.core.s3Operation.ObjectMetadata;
import com.example.s3backup.model.DumpMetadata;
import com.example.s3backup.util.JsonUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/**
 * Manager for data deduplication during backup operations.
 *
 * <p>This class manages deduplication of disk block data by tracking MD5 hashes of stored
 * dumps. When a disk block is uploaded, its MD5 hash is calculated and compared against
 * existing dumps. If a matching dump is found, the new dump is not uploaded; instead, the
 * reference count of the existing dump is incremented. This significantly reduces storage
 * requirements when multiple generations contain identical data blocks.</p>
 *
 * <p>Deduplication workflow:</p>
 * <ol>
 *   <li>Calculate MD5 hash of the incoming data</li>
 *   <li>Search reference index for matching MD5</li>
 *   <li>If found: increment reference count and return existing dump key</li>
 *   <li>If not found: upload new dump and add to reference index</li>
 * </ol>
 */
public class DedupManager {
    private static final Logger logger = LoggerFactory.getLogger(DedupManager.class);
    /** Suffix for metadata files */
    private static final String METADATA_SUFFIX = ".metadata.json";
    /** S3 key for the reference index file */
    private static final String REFERENCE_INDEX_KEY = "dedup/reference-index.json";

    /** S3 target operations for storage access */
    private final IS3TargetOperations target;
    /** In-memory index mapping dump keys to their metadata */
    private final Map<String, DumpMetadata> referenceIndex;

    /**
     * Constructs a DedupManager and loads the reference index from S3.
     *
     * <p>The reference index is loaded from S3 if it exists. If not found, an empty
     * index is created. The index maps dump keys (MD5 hashes) to DumpMetadata objects.</p>
     *
     * @param target the S3 target operations for storage access
     */
    public DedupManager(IS3TargetOperations target) {
        this.target = target;
        this.referenceIndex = new HashMap<>();
        loadReferenceIndex();
    }

    /**
     * Loads the reference index from S3.
     *
     * <p>This method attempts to load the reference index from S3. The index is stored
     * as a JSON file containing a map of dump keys to DumpMetadata objects. If the
     * index does not exist or cannot be loaded, a warning is logged and the index
     * remains empty.</p>
     */
    private void loadReferenceIndex() {
        try {
            if (target.doesObjectExist(REFERENCE_INDEX_KEY)) {
                String json = target.getObjectAsString(REFERENCE_INDEX_KEY);
                @SuppressWarnings("unchecked")
                Map<String, Map<String, Object>> indexMap = JsonUtil.fromJson(json, Map.class);
                indexMap.forEach((key, value) -> {
                    DumpMetadata metadata = new DumpMetadata();
                    metadata.setDumpId((String) value.get("dumpId"));
                    metadata.setMd5((String) value.get("md5"));
                    metadata.setStoragePath((String) value.get("storage-path"));
                    metadata.setSize(((Number) value.get("size")).longValue());
                    metadata.setReferenceCount(((Number) value.get("reference-count")).intValue());
                    referenceIndex.put(key, metadata);
                });
                logger.info("Loaded reference index with {} entries", referenceIndex.size());
            }
        } catch (Exception e) {
            logger.warn("Failed to load reference index, starting fresh", e);
        }
    }

    /**
     * Saves the reference index to S3.
     *
     * <p>This method serializes the in-memory reference index to JSON and uploads it
     * to S3. The index is saved to the key defined by REFERENCE_INDEX_KEY.</p>
     */
    private void saveReferenceIndex() {
        try {
            String json = JsonUtil.toJson(referenceIndex);
            target.post(REFERENCE_INDEX_KEY, json, "application/json");
        } catch (Exception e) {
            logger.error("Failed to save reference index", e);
        }
    }

    /**
     * Deduplicates a dump by checking if it already exists based on its MD5 hash.
     *
     * <p>This method searches the reference index for a dump with the same MD5 hash.
     * If found, the reference count of the existing dump is incremented. If not found,
     * the dump is uploaded as new data. The actual S3 key to use is returned.</p>
     *
     * @param dumpKey the requested S3 key for the dump
     * @param md5 the MD5 hash of the dump content
     * @return the actual S3 key to use (existing dump key if deduped, or the requested key)
     * @throws Exception if the deduplication or upload fails
     */
    public String dedupDump(String dumpKey, String md5) throws Exception {
        String existingKey = findExistingDump(md5);
        if (existingKey != null) {
            // Dedup hit: increment reference count and return existing key
            updateReferenceCount(existingKey);
            logger.info("Dedup: Using existing dump {} for MD5 {}", existingKey, md5);
            return existingKey;
        } else {
            // Dedup miss: upload new dump
            uploadNewDump(dumpKey, md5);
            return dumpKey;
        }
    }

    /**
     * Deduplicates a dump by checking if it already exists based on its MD5 hash.
     *
     * <p>This method searches the reference index for a dump with the same MD5 hash.
     * If found, the reference count of the existing dump is incremented. If not found,
     * the dump is uploaded as new data. The actual S3 key to use is returned.</p>
     *
     * @param dumpKey the requested S3 key for the dump
     * @param content the input stream containing the dump data
     * @param size the size of the dump in bytes
     * @param md5 the MD5 hash of the dump content
     * @return the actual S3 key to use (existing dump key if deduped, or the requested key)
     * @throws Exception if the deduplication or upload fails
     */
    public String dedupDump(String dumpKey, InputStream content, long size, String md5) throws Exception {
        String existingKey = findExistingDump(md5);
        if (existingKey != null) {
            // Dedup hit: increment reference count and return existing key
            updateReferenceCount(existingKey);
            logger.info("Dedup: Using existing dump {} for MD5 {}", existingKey, md5);
            return existingKey;
        } else {
            // Dedup miss: upload new dump
            uploadNewDump(dumpKey, content, size, md5);
            return dumpKey;
        }
    }

    /**
     * Finds an existing dump with the specified MD5 hash.
     *
     * <p>This method searches the reference index for a dump metadata object
     * with a matching MD5 hash. The first match is returned.</p>
     *
     * @param md5 the MD5 hash to search for
     * @return the dump key of the matching dump, or null if not found
     */
    private String findExistingDump(String md5) {
        return referenceIndex.values().stream()
                .filter(metadata -> md5.equals(metadata.getMd5()))
                .map(DumpMetadata::getStoragePath)
                .findFirst()
                .orElse(null);
    }

    /**
     * Increments the reference count for an existing dump.
     *
     * <p>This method increments the reference count of the specified dump and saves
     * the updated reference index to S3.</p>
     *
     * @param existingKey the storage path of the dump whose reference count to increment
     */
    private void updateReferenceCount(String existingKey) {
        referenceIndex.values().stream()
                .filter(metadata -> existingKey.equals(metadata.getStoragePath()))
                .findFirst()
                .ifPresent(metadata -> {
                    metadata.incrementReference();
                    saveReferenceIndex();
                    logger.debug("Incremented reference count for {}", existingKey);
                });
    }

    /**
     * Uploads a new dump to S3 from a file and adds it to the reference index.
     *
     * <p>This method reads the file, uploads the content to S3, calculates the
     * MD5 hash, and creates a DumpMetadata object tracking the hash, storage path, size,
     * and reference count (initialized to 1). The metadata is added to the reference index
     * and saved to S3.</p>
     *
     * @param dumpKey the S3 key where the dump will be stored (also the file path)
     * @param md5 the MD5 hash of the dump content
     * @throws Exception if reading the file or uploading fails
     */
    private void uploadNewDump(String dumpKey, String md5) throws Exception {
        File file = getFileFromResources(dumpKey);

        if (!file.exists()) {
            throw new IllegalArgumentException("File not found: " + dumpKey);
        }
        try (InputStream is = new FileInputStream(file)) {
            uploadNewDump(dumpKey, is, file.length(), md5);
        }
    }

    /**
     * Uploads a new dump to S3 from an input stream and adds it to the reference index.
     *
     * <p>This method uploads the content to S3 with the specified MD5 hash, creates
     * a DumpMetadata object tracking the hash, storage path, size, and reference count
     * (initialized to 1), and saves both the dump and its metadata to S3.</p>
     *
     * @param dumpKey the S3 key where the dump will be stored
     * @param content the input stream containing the dump data
     * @param size the size of the dump in bytes
     * @param md5 the MD5 hash of the dump content
     * @throws Exception if reading the stream or uploading fails
     */
    private void uploadNewDump(String dumpKey, InputStream content, long size, String md5) throws Exception {
        ObjectMetadata metadata = ObjectMetadata.builder()
                .contentLength(size)
                .contentType("application/octet-stream")
                .contentMD5(md5)
                .build();

        // Upload the dump content to S3
        target.post(dumpKey, content, metadata);

        // Create metadata object tracking the dump
        DumpMetadata dumpMetadata = new DumpMetadata(dumpKey, md5, dumpKey, size);
        referenceIndex.put(dumpKey, dumpMetadata);

        // Save metadata alongside the dump
        String metadataKey = dumpKey + METADATA_SUFFIX;
        String metadataJson = JsonUtil.toJson(dumpMetadata);
        target.post(metadataKey, metadataJson, "application/json");

        // Update and save reference index
        saveReferenceIndex();
        logger.info("Uploaded new dump {} with MD5 {}", dumpKey, md5);
    }

    /**
     * Gets the metadata for a dump from S3.
     *
     * <p>This method retrieves the DumpMetadata object for the specified dump key
     * by reading the metadata file from S3.</p>
     *
     * @param dumpKey the dump key to look up
     * @return the DumpMetadata object, or null if not found
     * @throws Exception if reading metadata from S3 fails
     */
    public DumpMetadata getDumpMetadata(String dumpKey) throws Exception {
        String metadataKey = dumpKey + METADATA_SUFFIX;
        if (target.doesObjectExist(metadataKey)) {
            String json = target.getObjectAsString(metadataKey);
            return JsonUtil.fromJson(json, DumpMetadata.class);
        }
        return null;
    }

    /**
     * Decrements the reference count for a dump and deletes it if count reaches zero.
     *
     * <p>This method searches the reference index for a dump with the specified storage path,
     * decrements its reference count, and if the count reaches zero, deletes both the dump
     * file and its metadata from S3 and removes it from the reference index.</p>
     *
     * @param dumpKey the storage path of the dump whose reference count to decrement
     */
    public void decrementReference(String dumpKey) {
        referenceIndex.values().stream()
                .filter(metadata -> dumpKey.equals(metadata.getStoragePath()))
                .findFirst()
                .ifPresent(metadata -> {
                    metadata.decrementReference();
                    if (metadata.getReferenceCount() <= 0) {
                        logger.info("No more references for {}, deleting", dumpKey);
                        try {
                            // Delete the dump file
                            target.deleteObject(dumpKey);
                            // Delete the metadata file
                            target.deleteObject(dumpKey + METADATA_SUFFIX);
                            // Remove from reference index
                            referenceIndex.remove(dumpKey);
                        } catch (Exception e) {
                            logger.error("Failed to delete dump " + dumpKey, e);
                        }
                    }
                    saveReferenceIndex();
                });
    }

    public File getFileFromResources(String resourcePath) {
        // 1. 获取 ClassLoader。这是访问 Classpath 资源的入口。
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();

        // 2. 从 Classpath 的根路径下查找资源。
        //    此时 "dumps/block-001" 是相对于 resources 目录的正确路径。
        URL resourceUrl = classLoader.getResource(resourcePath);

        // 3. 检查资源是否存在。如果 getResource() 返回 null，说明没找到。
        if (resourceUrl == null) {
            throw new IllegalArgumentException("资源未在 Classpath 中找到: " + resourcePath);
        }

        try {
            // 4. 将资源的 URL 转换为一个 File 对象。
            //    这是唯一可靠的将 Classpath 资源转换为 File 的方式。
            return Paths.get(resourceUrl.toURI()).toFile();
        } catch (Exception e) {
            // 如果 URL 的协议不是 "file:" (例如在 jar 包内)，这里会抛出异常
            throw new RuntimeException("无法将资源转换为文件", e);
        }
    }
}