package com.example.s3backup.core.s3Operation;

import com.example.s3backup.config.BackupConfig;
import com.example.s3backup.config.S3Config;
import com.example.s3backup.util.Md5Util;
import org.apache.commons.codec.binary.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * AWS S3 implementation of the S3 target operations interface.
 * 
 * <p>This class provides comprehensive functionality for interacting with AWS S3, including
 * object upload, download, deletion, copy, and bucket management. It handles authentication,
 * region configuration, and various metadata operations.</p>
 * 
 * <p>Key features include:</p>
 * <ul>
 *   <li>Automatic bucket creation with region constraints</li>
 *   <li>Base64 encoded secret key support</li>
 *   <li>Object metadata handling including MD5 and ETag</li>
 *   <li>Batch folder deletion</li>
 *   <li>Object copy operations</li>
 * </ul>
 */
public class AwsS3Target implements IS3TargetOperations {
    private static final Logger logger = LoggerFactory.getLogger(AwsS3Target.class);
    
    /** AWS S3 client for performing operations */
    private S3Client s3Client;
    /** Name of the S3 bucket */
    private String bucketName;
    /** AWS access key for authentication */
    private String accessKey;
    /** AWS secret key for authentication (may be Base64 encoded) */
    private String secretKey;
    /** AWS region where the bucket is located */
    private String region;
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
        this.region = s3Config.getRegion();
    }


    public void setS3Client(S3Client s3Client) {
        this.s3Client = s3Client;
    }

    /**
     * Returns the S3 client instance.
     * 
     * @return the S3 client
     */
    public S3Client getClient() {
        return s3Client;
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
     * Opens the S3 connection and initializes the S3 client.
     * 
     * <p>This method performs the following steps:</p>
     * <ol>
     *   <li>Checks if the S3 client is already initialized</li>
     *   <li>Decodes the secret key if it is Base64 encoded</li>
     *   <li>Creates AWS credentials and initializes the S3 client</li>
     *   <li>Checks if the bucket exists, creates it if it doesn't</li>
     * </ol>
     * 
     * @throws Exception if S3 client initialization fails
     */
    @Override
    public void open() throws Exception {
        if (s3Client != null) {
            logger.info("S3Client already initialized");
            return;
        }

        try {
            // Decode secret key if it is Base64 encoded
            String decodedSecretKey = secretKey;
            if (s3Config.isSecretKeyEncoded()) {
                decodedSecretKey = new String(Base64.decodeBase64(secretKey), StandardCharsets.UTF_8);
            }

            AwsBasicCredentials credentials = AwsBasicCredentials.create(accessKey, decodedSecretKey);
            
            s3Client = S3Client.builder()
                    .region(Region.of(region))
                    .credentialsProvider(StaticCredentialsProvider.create(credentials))
                    .build();

            if (!doesBucketExist(bucketName)) {
                createBucket(bucketName);
                logger.info("Bucket created: {}", bucketName);
            } else {
                logger.info("Using existing bucket: {}", bucketName);
            }
        } catch (Exception e) {
            logger.error("Failed to initialize S3Client", e);
            throw e;
        }
    }

    /**
     * Creates an S3 bucket with appropriate location constraints.
     * 
     * <p>Note: Buckets in the us-east-1 region do not require a location constraint.
     * All other regions must specify a location constraint.</p>
     * 
     * @param bucketName the name of the bucket to create
     */
    private void createBucket(String bucketName) {
        try {
            CreateBucketRequest.Builder builder = CreateBucketRequest.builder().bucket(bucketName);
            
            // Only set location constraint for regions other than us-east-1
            if (!Region.US_EAST_1.id().equals(region)) {
                builder = builder.createBucketConfiguration(
                        CreateBucketConfiguration.builder()
                                .locationConstraint(bucketLocationConstraint(region))
                                .build()
                );
            }
            
            s3Client.createBucket(builder.build());
            logger.info("Bucket {} created successfully", bucketName);
        } catch (Exception e) {
            logger.error("Failed to create bucket: " + bucketName, e);
            throw new RuntimeException("Failed to create bucket: " + bucketName, e);
        }
    }

    /**
     * Returns the bucket location constraint for the specified region.
     * 
     * @param region the AWS region
     * @return the bucket location constraint
     */
    private BucketLocationConstraint bucketLocationConstraint(String region) {
        return BucketLocationConstraint.fromValue(region);
    }

    /**
     * Closes the S3 client and releases resources.
     * 
     * @throws Exception if closing the S3 client fails
     */
    @Override
    public void close() throws Exception {
        if (s3Client != null) {
            s3Client.close();
            s3Client = null;
            logger.info("S3Client closed");
        }
    }

    /**
     * Uploads an object to S3 from an input stream with metadata.
     * 
     * @param key the S3 object key
     * @param content the input stream containing the object data
     * @param metadata the object metadata including content length, content type, and MD5
     * @throws Exception if the upload fails
     */
    @Override
    public void post(String key, InputStream content, ObjectMetadata metadata) throws Exception {
        try {
            PutObjectRequest.Builder builder = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .contentLength(metadata.contentLength())
                    .contentType(metadata.contentType());

            if (metadata.contentMD5() != null && !metadata.contentMD5().isEmpty()) {
                builder = builder.contentMD5(metadata.contentMD5());
            }
            builder = builder.metadata(metadata.metadata());

            PutObjectRequest request = builder.build();
            s3Client.putObject(request, RequestBody.fromInputStream(content, metadata.contentLength()));
            logger.info("Uploaded object: {}", key);
        } catch (Exception e) {
            logger.error("Failed to upload object: " + key, e);
            throw e;
        }
    }

    /**
     * Uploads a string as an object to S3 with automatic MD5 calculation.
     * 
     * @param key the S3 object key
     * @param content the string content to upload
     * @param contentType the content type (e.g., "text/plain", "application/json")
     * @throws Exception if the upload fails
     */
    @Override
    public void post(String key, String content, String contentType) throws Exception {
        try {
            byte[] contentBytes = content.getBytes(StandardCharsets.UTF_8);
            String md5 = Md5Util.calculateMd5(new ByteArrayInputStream(contentBytes));
            
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .contentLength((long) contentBytes.length)
                    .contentType(contentType)
                    .contentMD5(md5)
                    .build();

            s3Client.putObject(request, RequestBody.fromBytes(contentBytes));
            logger.info("Uploaded text object: {}", key);
        } catch (Exception e) {
            logger.error("Failed to upload text object: " + key, e);
            throw e;
        }
    }

    /**
     * Downloads an object from S3 as a response input stream.
     * 
     * @param key the S3 object key
     * @return the response input stream containing the object data
     * @throws Exception if the download fails
     */
    @Override
    public ResponseInputStream<GetObjectResponse> getObject(String key) throws Exception {
        try {
            GetObjectRequest request = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();
            return s3Client.getObject(request);
        } catch (Exception e) {
            logger.error("Failed to get object: " + key, e);
            throw e;
        }
    }

    /**
     * Downloads an object from S3 and reads it as a string.
     * 
     * @param key the S3 object key
     * @return the object content as a string
     * @throws Exception if the download or read fails
     */
    @Override
    public String getObjectAsString(String key) throws Exception {
        try (ResponseInputStream<GetObjectResponse> s3Object = getObject(key)) {
            return new String(s3Object.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            logger.error("Failed to read object as string: " + key, e);
            throw e;
        }
    }

    /**
     * Gets the MD5 hash (ETag) of an S3 object.
     * 
     * <p>Note: S3 ETags may be wrapped in quotes, which are removed in this method.</p>
     * 
     * @param key the S3 object key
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
     * Gets the metadata of an S3 object.
     * 
     * @param key the S3 object key
     * @return the object metadata including content length, content type, ETag, and custom metadata
     * @throws Exception if retrieving metadata fails
     */
    @Override
    public ObjectMetadata getObjectMetadata(String key) throws Exception {
        try {
            HeadObjectRequest request = HeadObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();
            HeadObjectResponse response = s3Client.headObject(request);
            
            ObjectMetadata metadata = ObjectMetadata.builder()
                    .contentLength(response.contentLength())
                    .contentType(response.contentType())
                    .eTag(response.eTag())
                    .build();
            
            response.metadata().forEach(metadata::putMetadata);
            
            return metadata;
        } catch (Exception e) {
            logger.error("Failed to get metadata for object: " + key, e);
            throw e;
        }
    }

    /**
     * Checks if an object exists in S3.
     * 
     * @param key the S3 object key
     * @return true if the object exists, false otherwise
     * @throws Exception if checking existence fails (other than object not found)
     */
    @Override
    public boolean doesObjectExist(String key) throws Exception {
        try {
            HeadObjectRequest request = HeadObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();
            s3Client.headObject(request);
            return true;
        } catch (NoSuchKeyException e) {
            return false;
        } catch (Exception e) {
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
            HeadBucketRequest request = HeadBucketRequest.builder().bucket(bucketName).build();
            s3Client.headBucket(request);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Deletes a single object from S3.
     * 
     * @param key the S3 object key to delete
     * @throws Exception if the deletion fails
     */
    @Override
    public void deleteObject(String key) throws Exception {
        try {
            DeleteObjectRequest request = DeleteObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();
            s3Client.deleteObject(request);
            logger.info("Deleted object: {}", key);
        } catch (Exception e) {
            logger.error("Failed to delete object: " + key, e);
            throw e;
        }
    }

    /**
     * Deletes a folder and all objects within it from S3.
     * 
     * <p>This method lists all objects with the given prefix and deletes them one by one.</p>
     * 
     * @param prefix the folder prefix to delete
     * @throws Exception if the deletion fails
     */
    @Override
    public void deleteFolder(String prefix) throws Exception {
        try {
            ListObjectsV2Request request = ListObjectsV2Request.builder()
                    .bucket(bucketName)
                    .prefix(prefix)
                    .build();

            ListObjectsV2Response response = s3Client.listObjectsV2(request);
            List<software.amazon.awssdk.services.s3.model.S3Object> objects = response.contents();

            // Delete each object in the folder
            for (software.amazon.awssdk.services.s3.model.S3Object object : objects) {
                deleteObject(object.key());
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
            CopyObjectRequest request = CopyObjectRequest.builder()
                    .copySource(bucketName + "/" + sourceKey)
                    .bucket(bucketName)
                    .key(destinationKey)
                    .build();
            s3Client.copyObject(request);
            logger.info("Copied object from {} to {}", sourceKey, destinationKey);
        } catch (Exception e) {
            logger.error("Failed to copy object from {} to {}", sourceKey, destinationKey, e);
            throw e;
        }
    }
}