package com.example.s3backup.core.s3Operation;

import java.util.HashMap;
import java.util.Map;

/**
 * Metadata for S3 objects with builder pattern support.
 * 
 * <p>This class encapsulates metadata associated with S3 objects, including content length,
 * content type, MD5 hash, ETag, and custom metadata key-value pairs. It provides both
 * fluent builder methods for constructing metadata and getter methods for retrieving values.</p>
 */
public class ObjectMetadata {
    /** Length of the object content in bytes */
    private Long contentLength;
    /** MIME content type of the object (e.g., "application/json", "text/plain") */
    private String contentType;
    /** MD5 hash of the object content for integrity verification */
    private String contentMD5;
    /** ETag returned by S3 (typically the MD5 hash of the content) */
    private String eTag;
    /** Custom metadata key-value pairs associated with the object */
    private final Map<String, String> metadata;

    /**
     * Creates a new ObjectMetadata with an empty custom metadata map.
     */
    public ObjectMetadata() {
        this.metadata = new HashMap<>();
    }

    /**
     * Returns the content length.
     * 
     * @return the content length in bytes
     */
    public Long contentLength() {
        return contentLength;
    }

    /**
     * Returns the content type.
     * 
     * @return the MIME content type
     */
    public String contentType() {
        return contentType;
    }

    /**
     * Returns the MD5 hash.
     * 
     * @return the MD5 hash of the content
     */
    public String contentMD5() {
        return contentMD5;
    }

    /**
     * Returns the ETag.
     * 
     * @return the ETag value
     */
    public String eTag() {
        return eTag;
    }

    /**
     * Returns the custom metadata map.
     * 
     * @return the map of custom metadata key-value pairs
     */
    public Map<String, String> metadata() {
        return metadata;
    }

    /**
     * Sets the content length and returns this instance for method chaining.
     * 
     * @param contentLength the content length in bytes
     * @return this ObjectMetadata instance
     */
    public ObjectMetadata contentLength(Long contentLength) {
        this.contentLength = contentLength;
        return this;
    }

    /**
     * Sets the content type and returns this instance for method chaining.
     * 
     * @param contentType the MIME content type
     * @return this ObjectMetadata instance
     */
    public ObjectMetadata contentType(String contentType) {
        this.contentType = contentType;
        return this;
    }

    /**
     * Sets the MD5 hash and returns this instance for method chaining.
     * 
     * @param contentMD5 the MD5 hash of the content
     * @return this ObjectMetadata instance
     */
    public ObjectMetadata contentMD5(String contentMD5) {
        this.contentMD5 = contentMD5;
        return this;
    }

    /**
     * Sets the ETag and returns this instance for method chaining.
     * 
     * @param eTag the ETag value
     * @return this ObjectMetadata instance
     */
    public ObjectMetadata eTag(String eTag) {
        this.eTag = eTag;
        return this;
    }

    /**
     * Adds a custom metadata key-value pair and returns this instance for method chaining.
     * 
     * @param key the metadata key
     * @param value the metadata value
     * @return this ObjectMetadata instance
     */
    public ObjectMetadata putMetadata(String key, String value) {
        this.metadata.put(key, value);
        return this;
    }

    /**
     * Creates a new Builder for constructing ObjectMetadata instances.
     * 
     * @return a new Builder instance
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Builder class for constructing ObjectMetadata instances with fluent API.
     */
    public static class Builder {
        /** The ObjectMetadata being built */
        private final ObjectMetadata metadata;

        /**
         * Creates a new Builder with an empty ObjectMetadata instance.
         */
        private Builder() {
            this.metadata = new ObjectMetadata();
        }

        /**
         * Sets the content length and returns this builder for method chaining.
         * 
         * @param contentLength the content length in bytes
         * @return this Builder instance
         */
        public Builder contentLength(Long contentLength) {
            metadata.contentLength = contentLength;
            return this;
        }

        /**
         * Sets the content type and returns this builder for method chaining.
         * 
         * @param contentType the MIME content type
         * @return this Builder instance
         */
        public Builder contentType(String contentType) {
            metadata.contentType = contentType;
            return this;
        }

        /**
         * Sets the MD5 hash and returns this builder for method chaining.
         * 
         * @param contentMD5 the MD5 hash of the content
         * @return this Builder instance
         */
        public Builder contentMD5(String contentMD5) {
            metadata.contentMD5 = contentMD5;
            return this;
        }

        /**
         * Sets the ETag and returns this builder for method chaining.
         * 
         * @param eTag the ETag value
         * @return this Builder instance
         */
        public Builder eTag(String eTag) {
            metadata.eTag = eTag;
            return this;
        }

        /**
         * Adds a custom metadata key-value pair and returns this builder for method chaining.
         * 
         * @param key the metadata key
         * @param value the metadata value
         * @return this Builder instance
         */
        public Builder putMetadata(String key, String value) {
            metadata.metadata.put(key, value);
            return this;
        }

        /**
         * Builds and returns the ObjectMetadata instance.
         * 
         * @return the constructed ObjectMetadata
         */
        public ObjectMetadata build() {
            return metadata;
        }
    }
}