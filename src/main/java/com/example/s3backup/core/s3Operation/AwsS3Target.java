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
            PutObjectRequest request = new PutObjectRequest();
            request.setBucketName(bucketName);
            request.setObjectKey(key);
            request.setContentLength(metadata.contentLength());
            request.setContentType(metadata.contentType());
            request.setContentMd5(metadata.contentMD5());
            request.setMetadata(metadata.metadata());

            obsClient.putObject(request, content);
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
            String md5 = Md5Util.calculateMd5(new ByteArrayInputStream(contentBytes));
            
            PutObjectRequest request = new PutObjectRequest();
            request.setBucketName(bucketName);
            request.setObjectKey(key);
            request.setContentLength((long) contentBytes.length);
            request.setContentType(contentType);
            request.setContentMd5(md5);

            obsClient.putObject(request, new ByteArrayInputStream(contentBytes));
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
            
            ObjectMetadataResponse response = obsClient.getObjectMetadata(request);
            
            ObjectMetadata metadata = ObjectMetadata.builder()
                    .contentLength(response.getContentLength())
                    .contentType(response.getContentType())
                    .eTag(response.getEtag())
                    .build();
            
            response.getMetadata().forEach(metadata::putMetadata);
            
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
            // Check if it's a "Not Found" exception
            if (e.getMessage().contains("404") || e.getMessage().contains("Not Found")) {
                return false;
            }
            logger.error("Error checking object existence: " + key, e);
            throw e;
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
            HeadBucketRequest request = new HeadBucketRequest(bucketName);
            obsClient.headBucket(request);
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