package com.example.s3backup.core.s3Operation;

import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.io.InputStream;

/**
 * Interface defining S3 target operations for backup and restore.
 * 
 * <p>This interface provides a contract for all S3-related operations needed by the
 * backup and restore system, including object upload, download, deletion, copying,
 * and metadata retrieval.</p>
 */
public interface IS3TargetOperations {
    /**
     * Opens the S3 connection and initializes any required resources.
     * 
     * @throws Exception if opening the connection fails
     */
    void open() throws Exception;
    
    /**
     * Closes the S3 connection and releases any held resources.
     * 
     * @throws Exception if closing the connection fails
     */
    void close() throws Exception;
    
    /**
     * Uploads an object to S3 from an input stream with metadata.
     * 
     * @param key the S3 object key
     * @param content the input stream containing the object data
     * @param metadata the object metadata
     * @throws Exception if the upload fails
     */
    void post(String key, InputStream content, ObjectMetadata metadata) throws Exception;
    
    /**
     * Uploads a string as an object to S3 with the specified content type.
     * 
     * @param key the S3 object key
     * @param content the string content to upload
     * @param contentType the content type (e.g., "text/plain", "application/json")
     * @throws Exception if the upload fails
     */
    void post(String key, String content, String contentType) throws Exception;
    
    /**
     * Downloads an object from S3.
     * 
     * @param key the S3 object key
     * @return the response input stream containing the object data
     * @throws Exception if the download fails
     */
    ResponseInputStream<GetObjectResponse> getObject(String key) throws Exception;
    
    /**
     * Downloads an object from S3 and reads it as a string.
     * 
     * @param key the S3 object key
     * @return the object content as a string
     * @throws Exception if the download or read fails
     */
    String getObjectAsString(String key) throws Exception;
    
    /**
     * Gets the MD5 hash (ETag) of an S3 object.
     * 
     * @param key the S3 object key
     * @return the MD5 hash of the object
     * @throws Exception if retrieving the MD5 fails
     */
    String getObjectMd5(String key) throws Exception;
    
    /**
     * Gets the metadata of an S3 object.
     * 
     * @param key the S3 object key
     * @return the object metadata
     * @throws Exception if retrieving metadata fails
     */
    ObjectMetadata getObjectMetadata(String key) throws Exception;
    
    /**
     * Checks if an object exists in S3.
     * 
     * @param key the S3 object key
     * @return true if the object exists, false otherwise
     * @throws Exception if checking existence fails
     */
    boolean doesObjectExist(String key) throws Exception;
    
    /**
     * Checks if a bucket exists.
     * 
     * @param bucketName the bucket name to check
     * @return true if the bucket exists, false otherwise
     * @throws Exception if checking bucket existence fails
     */
    boolean doesBucketExist(String bucketName) throws Exception;
    
    /**
     * Deletes a single object from S3.
     * 
     * @param key the S3 object key to delete
     * @throws Exception if the deletion fails
     */
    void deleteObject(String key) throws Exception;
    
    /**
     * Deletes a folder and all objects within it from S3.
     * 
     * @param prefix the folder prefix to delete
     * @throws Exception if the deletion fails
     */
    void deleteFolder(String prefix) throws Exception;
    
    /**
     * Copies an object from one location to another.
     * 
     * @param sourceKey the source object key
     * @param destinationKey the destination object key
     * @throws Exception if the copy operation fails
     */
    void copyObject(String sourceKey, String destinationKey) throws Exception;
}