package com.example.s3backup.config;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Configuration class for Huawei Cloud OBS connection parameters.
 * 
 * <p>This class encapsulates all necessary parameters to establish a connection with Huawei Cloud OBS,
 * including endpoint, bucket name, access credentials, and encoding options.</p>
 */
public class S3Config {
    @JsonProperty("endpoint")
    /** Huawei Cloud OBS endpoint URL (e.g., "https://obs.cn-north-1.myhuaweicloud.com") */
    private String endpoint;

    @JsonProperty("bucket-name")
    /** Name of the OBS bucket to use for backup and restore operations */
    private String bucketName;

    @JsonProperty("access-key")
    /** Huawei Cloud access key ID for authentication */
    private String accessKey;

    @JsonProperty("secret-key")
    /** Huawei Cloud secret access key for authentication (may be Base64 encoded if secretKeyEncoded is true) */
    private String secretKey;

    @JsonProperty("secret-key-encoded")
    /** Indicates whether the secret key is Base64 encoded (default: false) */
    private boolean secretKeyEncoded;

    /**
     * Default constructor initializing secretKeyEncoded to false.
     */
    public S3Config() {
        this.secretKeyEncoded = false;
    }

    /**
     * Returns the Huawei Cloud OBS endpoint.
     * 
     * @return the OBS endpoint URL string
     */
    public String getEndpoint() {
        return endpoint;
    }

    /**
     * Sets the Huawei Cloud OBS endpoint.
     * 
     * @param endpoint the OBS endpoint URL string
     */
    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    /**
     * Returns the S3 bucket name.
     * 
     * @return the bucket name
     */
    public String getBucketName() {
        return bucketName;
    }

    /**
     * Sets the S3 bucket name.
     * 
     * @param bucketName the bucket name
     */
    public void setBucketName(String bucketName) {
        this.bucketName = bucketName;
    }

    /**
     * Returns the AWS access key.
     * 
     * @return the access key
     */
    public String getAccessKey() {
        return accessKey;
    }

    /**
     * Sets the AWS access key.
     * 
     * @param accessKey the access key
     */
    public void setAccessKey(String accessKey) {
        this.accessKey = accessKey;
    }

    /**
     * Returns the AWS secret key.
     * 
     * @return the secret key
     */
    public String getSecretKey() {
        return secretKey;
    }

    /**
     * Sets the AWS secret key.
     * 
     * @param secretKey the secret key
     */
    public void setSecretKey(String secretKey) {
        this.secretKey = secretKey;
    }

    /**
     * Returns whether the secret key is Base64 encoded.
     * 
     * @return true if the secret key is encoded, false otherwise
     */
    public boolean isSecretKeyEncoded() {
        return secretKeyEncoded;
    }

    /**
     * Sets whether the secret key is Base64 encoded.
     * 
     * @param secretKeyEncoded true if the secret key is encoded, false otherwise
     */
    public void setSecretKeyEncoded(boolean secretKeyEncoded) {
        this.secretKeyEncoded = secretKeyEncoded;
    }
}