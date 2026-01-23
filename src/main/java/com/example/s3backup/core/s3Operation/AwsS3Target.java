package com.example.s3backup.core.s3Operation;

import com.example.s3backup.config.BackupConfig;
import com.example.s3backup.config.S3Config;
import com.example.s3backup.util.Md5Util;
import com.obs.services.ObsClient;
import com.obs.services.model.*;
import org.apache.commons.codec.binary.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Huawei Cloud OBS implementation of the S3 target operations interface.
 * 
 * <p>This class provides comprehensive functionality for interacting with Huawei Cloud OBS, including
 * object upload, download, deletion, copy, and bucket management. It handles authentication,
 * endpoint configuration, and various metadata operations.</p>
 * 
 * <p>Key features include:</p>
 * <ul>
 *   <li>Automatic bucket creation with endpoint configuration</li>
 *   <li>Base64 encoded secret key support</li>
 *   <li>Object metadata handling including MD5 and ETag</li>
 *   <li>Batch folder deletion</li>
 *   <li>Object copy operations</li>
 * </ul>
 */
public class AwsS3Target implements IS3TargetOperations {
    private static final Logger logger = LoggerFactory.getLogger(AwsS3Target.class);
    
    /** Huawei Cloud OBS client for performing operations */
    private ObsClient obsClient;
    /** Name of the OBS bucket */
    private String bucketName;
    /** Huawei Cloud access key for authentication */
    private String accessKey;
    /** Huawei Cloud secret key for authentication (may be Base64 encoded) */
    private String secretKey;
    /** Huawei Cloud OBS endpoint URL */
    private String endpoint;
    /** S3 configuration object containing connection parameters */
    private S3Config s3Config;
    /** Backup configuration object containing operational parameters */
    private BackupConfig backupConfig;

    /**
     * Constructs an AwsS3Target with the specified S3 and backup configurations.
     * 
     * @param s3Config the S3 configuration containing credentials and bucket information
     * @param backupConfig the backup configuration for operational parameters
     */
    public AwsS3Target(S3Config s3Config, BackupConfig backupConfig) {
        this.s3Config = s3Config;
        this.backupConfig = backupConfig;
        this.bucketName = s3Config.getBucketName();
        this.accessKey = s3Config.getAccessKey();
        this.secretKey = s3Config.getSecretKey();
        this.endpoint = s3Config.getEndpoint();
    }


    public void setObsClient(ObsClient obsClient) {
        this.obsClient = obsClient;
    }

    /**
     * Returns the OBS client instance.
     * 
     * @return the OBS client
     */
    public ObsClient getClient() {
        return obsClient;
    }

    /**
     * Returns the bucket name.
     * 
     * @return the bucket name
     */
    public String getBucketName() {
        return bucketName;
    }

    /**
     * Opens the OBS connection and initializes the OBS client.
     * 
     * <p>This method performs the following steps:</p>
     * <ol>
     *   <li>Checks if the OBS client is already initialized</li>
     *   <li>Decodes the secret key if it is Base64 encoded</li>
     *   <li>Initializes the OBS client with endpoint and credentials</li>
     *   <li>Checks if the bucket exists, creates it if it doesn't</li>
     * </ol>
     * 
     * @throws Exception if OBS client initialization fails
     */
    @Override
    public void open() throws Exception {
        if (obsClient != null) {
            logger.info("ObsClient already initialized");
            return;
        }

        try {
            // Decode secret key if it is Base64 encoded
            String decodedSecretKey = secretKey;
            if (s3Config.isSecretKeyEncoded()) {
                decodedSecretKey = new String(Base64.decodeBase64(secretKey), StandardCharsets.UTF_8);
            }

            // Initialize OBS client
            obsClient = new ObsClient(accessKey, decodedSecretKey, endpoint);

            if (!doesBucketExist(bucketName)) {
                createBucket(bucketName);
                logger.info("Bucket created: {}", bucketName);
            } else {
                logger.info("Using existing bucket: {}", bucketName);
            }
        } catch (Exception e) {
            logger.error("Failed to initialize ObsClient", e);
            throw e;
        }
    }

    /**
     * Creates an OBS bucket.
     * 
     * @param bucketName the name of the bucket to create
     */
    private void createBucket(String bucketName) {
        try {
            CreateBucketRequest request = new CreateBucketRequest(bucketName);
            
            obsClient.createBucket(request);
            logger.info("Bucket {} created successfully", bucketName);
        } catch (Exception e) {
            logger.error("Failed to create bucket: " + bucketName, e);
            throw new RuntimeException("Failed to create bucket: " + bucketName, e);
        }
    }

    /**
     * Closes the OBS client and releases resources.
     * 
     * @throws Exception if closing the OBS client fails
     */
    @Override
    public void close() throws Exception {
        if (obsClient != null) {
            obsClient.close();
            obsClient = null;
            logger.info("ObsClient closed");
        }
    }

    /**
     * Uploads an object to OBS from an input stream with metadata.
     * 
     * @param key the OBS object key
     * @param content the input stream containing the object data
     * @param metadata the object metadata including content length, content type, and MD5
     * @throws Exception if the upload fails
     */
    @Override
    public void post(String key, InputStream content, ObjectMetadata metadata) throws Exception {
        try {
            // 使用华为云OBS SDK的ObjectMetadata
            com.obs.services.model.ObjectMetadata obsMetadata = new com.obs.services.model.ObjectMetadata();
            obsMetadata.setContentLength(metadata.contentLength());
            obsMetadata.setContentType(metadata.contentType());
            obsMetadata.setContentMd5(metadata.contentMD5());
            if (metadata.metadata() != null) {
                // 转换Map<String, String>到Map<String, Object>
                metadata.metadata().forEach(obsMetadata::addUserMetadata);
            }

            obsClient.putObject(bucketName, key, content, obsMetadata);
            logger.info("Uploaded object: {}", key);
        } catch (Exception e) {
            logger.error("Failed to upload object: " + key, e);
            throw e;
        }
    }

    /**
     * Uploads a string as an object to OBS with automatic MD5 calculation.
     * 
     * @param key the OBS object key
     * @param content the string content to upload
     * @param contentType the content type (e.g., "text/plain", "application/json")
     * @throws Exception if the upload fails
     */
    @Override
    public void post(String key, String content, String contentType) throws Exception {
        try {
            byte[] contentBytes = content.getBytes(StandardCharsets.UTF_8);
            ByteArrayInputStream contentStream = new ByteArrayInputStream(contentBytes);
            String md5 = Md5Util.calculateMd5(contentStream);
            contentStream.reset();
            
            // 使用华为云OBS SDK的ObjectMetadata
            com.obs.services.model.ObjectMetadata obsMetadata = new com.obs.services.model.ObjectMetadata();
            obsMetadata.setContentLength((long) contentBytes.length);
            obsMetadata.setContentType(contentType);
            obsMetadata.setContentMd5(md5);

            obsClient.putObject(bucketName, key, contentStream, obsMetadata);
            logger.info("Uploaded text object: {}", key);
        } catch (Exception e) {
            logger.error("Failed to upload text object: " + key, e);
            throw e;
        }
    }

    /**
     * Downloads an object from OBS as an input stream.
     * 
     * @param key the OBS object key
     * @return the input stream containing the object data
     * @throws Exception if the download fails
     */
    @Override
    public InputStream getObject(String key) throws Exception {
        try {
            GetObjectRequest request = new GetObjectRequest();
            request.setBucketName(bucketName);
            request.setObjectKey(key);
            
            ObsObject obsObject = obsClient.getObject(request);
            return obsObject.getObjectContent();
        } catch (Exception e) {
            logger.error("Failed to get object: " + key, e);
            throw e;
        }
    }

    /**
     * Downloads an object from OBS and reads it as a string.
     * 
     * @param key the OBS object key
     * @return the object content as a string
     * @throws Exception if the download or read fails
     */
    @Override
    public String getObjectAsString(String key) throws Exception {
        try (InputStream objectStream = getObject(key)) {
            return new String(objectStream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            logger.error("Failed to read object as string: " + key, e);
            throw e;
        }
    }

    /**
     * Gets the MD5 hash (ETag) of an OBS object.
     * 
     * <p>Note: OBS ETags may be wrapped in quotes, which are removed in this method.</p>
     * 
     * @param key the OBS object key
     * @return the MD5 hash of the object
     * @throws Exception if retrieving the MD5 fails
     */
    @Override
    public String getObjectMd5(String key) throws Exception {
        try {
            ObjectMetadata metadata = getObjectMetadata(key);
            String etag = metadata.eTag();
            // Remove quotes from ETag if present
            if (etag != null && etag.startsWith("\"") && etag.endsWith("\"")) {
                etag = etag.substring(1, etag.length() - 1);
            }
            return etag;
        } catch (Exception e) {
            logger.error("Failed to get MD5 for object: " + key, e);
            throw e;
        }
    }

    /**
     * Gets the metadata of an OBS object.
     * 
     * @param key the OBS object key
     * @return the object metadata including content length, content type, ETag, and custom metadata
     * @throws Exception if retrieving metadata fails
     */
    @Override
    public ObjectMetadata getObjectMetadata(String key) throws Exception {
        try {
            GetObjectMetadataRequest request = new GetObjectMetadataRequest();
            request.setBucketName(bucketName);
            request.setObjectKey(key);
            
            com.obs.services.model.ObjectMetadata obsMetadata = obsClient.getObjectMetadata(request);
            
            ObjectMetadata metadata = ObjectMetadata.builder()
                    .contentLength(obsMetadata.getContentLength())
                    .contentType(obsMetadata.getContentType())
                    .eTag(obsMetadata.getEtag())
                    .build();
            
            // 华为云OBS SDK中没有直接获取所有用户元数据的方法
            // 可以通过getAllMetadata()获取所有元数据，然后过滤出用户元数据
            java.util.Map<String, Object> allMetadata = obsMetadata.getAllMetadata();
            if (allMetadata != null) {
                allMetadata.forEach((k, v) -> {
                    // 用户元数据通常以"x-obs-meta-"为前缀
                    if (k.startsWith("x-obs-meta-")) {
                        // 移除前缀后作为自定义元数据键
                        String customKey = k.substring("x-obs-meta-".length());
                        metadata.putMetadata(customKey, v != null ? v.toString() : null);
                    }
                });
            }
            
            return metadata;
        } catch (Exception e) {
            logger.error("Failed to get metadata for object: " + key, e);
            throw e;
        }
    }

    /**
     * Checks if an object exists in OBS.
     * 
     * @param key the OBS object key
     * @return true if the object exists, false otherwise
     * @throws Exception if checking existence fails (other than object not found)
     */
    @Override
    public boolean doesObjectExist(String key) throws Exception {
        try {
            GetObjectMetadataRequest request = new GetObjectMetadataRequest();
            request.setBucketName(bucketName);
            request.setObjectKey(key);
            
            obsClient.getObjectMetadata(request);
            return true;
        } catch (Exception e) {
            // 任何异常都视为对象不存在
            logger.error("Error checking object existence: " + key, e);
            return false;
        }
    }

    /**
     * Checks if a bucket exists.
     * 
     * @param bucketName the bucket name to check
     * @return true if the bucket exists, false otherwise
     * @throws Exception if checking bucket existence fails
     */
    @Override
    public boolean doesBucketExist(String bucketName) throws Exception {
        try {
            obsClient.headBucket(bucketName);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Deletes a single object from OBS.
     * 
     * @param key the OBS object key to delete
     * @throws Exception if the deletion fails
     */
    @Override
    public void deleteObject(String key) throws Exception {
        try {
            DeleteObjectRequest request = new DeleteObjectRequest();
            request.setBucketName(bucketName);
            request.setObjectKey(key);
            
            obsClient.deleteObject(request);
            logger.info("Deleted object: {}", key);
        } catch (Exception e) {
            logger.error("Failed to delete object: " + key, e);
            throw e;
        }
    }

    /**
     * Deletes a folder and all objects within it from OBS.
     * 
     * <p>This method lists all objects with the given prefix and deletes them one by one.</p>
     * 
     * @param prefix the folder prefix to delete
     * @throws Exception if the deletion fails
     */
    @Override
    public void deleteFolder(String prefix) throws Exception {
        try {
            ListObjectsRequest request = new ListObjectsRequest();
            request.setBucketName(bucketName);
            request.setPrefix(prefix);

            ObjectListing response = obsClient.listObjects(request);
            List<ObsObject> objects = response.getObjects();

            // Delete each object in the folder
            for (ObsObject object : objects) {
                deleteObject(object.getObjectKey());
            }

            logger.info("Deleted folder and contents: {}", prefix);
        } catch (Exception e) {
            logger.error("Failed to delete folder: " + prefix, e);
            throw e;
        }
    }

    /**
     * Copies an object from one location to another within the same bucket.
     * 
     * @param sourceKey the source object key
     * @param destinationKey the destination object key
     * @throws Exception if the copy operation fails
     */
    @Override
    public void copyObject(String sourceKey, String destinationKey) throws Exception {
        try {
            CopyObjectRequest request = new CopyObjectRequest();
            request.setSourceBucketName(bucketName);
            request.setSourceObjectKey(sourceKey);
            request.setDestinationBucketName(bucketName);
            request.setDestinationObjectKey(destinationKey);
            
            obsClient.copyObject(request);
            logger.info("Copied object from {} to {}", sourceKey, destinationKey);
        } catch (Exception e) {
            logger.error("Failed to copy object from {} to {}", sourceKey, destinationKey, e);
            throw e;
        }
    }
}