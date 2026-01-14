package com.example.s3backup.util;

import org.apache.commons.codec.digest.DigestUtils;

import java.io.*;
import java.nio.file.Files;

/**
 * Utility class for calculating MD5 hashes.
 * 
 * <p>This class provides static methods for calculating MD5 hash values from
 * various input types including input streams, strings, files, and byte arrays.
 * MD5 hashes are used for data integrity verification in the backup and restore process.</p>
 */
public class Md5Util {
    /**
     * Calculates the MD5 hash of an input stream.
     * 
     * @param input the input stream to calculate the hash for
     * @return the MD5 hash as a hexadecimal string
     * @throws IOException if reading from the input stream fails
     */
    public static String calculateMd5(InputStream input) throws IOException {
        return DigestUtils.md5Hex(input);
    }

    /**
     * Calculates the MD5 hash of a string.
     * 
     * @param content the string to calculate the hash for
     * @return the MD5 hash as a hexadecimal string
     */
    public static String calculateMd5(String content) {
        return DigestUtils.md5Hex(content);
    }

    /**
     * Calculates the MD5 hash of a file.
     * 
     * @param file the file to calculate the hash for
     * @return the MD5 hash as a hexadecimal string
     * @throws IOException if reading the file fails
     */
    public static String calculateMd5(File file) throws IOException {
        try (InputStream is = Files.newInputStream(file.toPath())) {
            return DigestUtils.md5Hex(is);
        }
    }

    /**
     * Calculates the MD5 hash of a byte array.
     * 
     * @param data the byte array to calculate the hash for
     * @return the MD5 hash as a hexadecimal string
     */
    public static String calculateMd5(byte[] data) {
        return DigestUtils.md5Hex(data);
    }
}