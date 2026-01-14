package com.example.s3backup.util;

/**
 * Utility class for S3 object key (path) operations.
 *
 * <p>This class provides static methods for generating, parsing, validating, and normalizing
 * S3 object keys. S3 keys are similar to file paths and use "/" as the delimiter.</p>
 */
public class S3Util {
    /** S3 path delimiter (forward slash) */
    private static final String S3_DELIMITER = "/";

    /**
     * Generates an S3 key from multiple path parts.
     *
     * <p>This method joins the provided parts with the S3 delimiter, removes any leading
     * or trailing slashes from individual parts, and normalizes the result. Empty or null
     * parts are ignored.</p>
     *
     * <p>Examples:</p>
     * <ul>
     *   <li>generateKey("generations", "gen-001", "config") -> "generations/gen-001/config"</li>
     *   <li>generateKey("/generations/", "gen-001", "/config/") -> "generations/gen-001/config"</li>
     * </ul>
     *
     * @param parts the path parts to join
     * @return the normalized S3 key
     */
    public static String generateKey(String... parts) {
        if (parts == null || parts.length == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (parts[i] != null && !parts[i].isEmpty()) {
                if (sb.length() > 0) {
                    sb.append(S3_DELIMITER);
                }
                // Remove leading and trailing slashes from each part
                sb.append(parts[i].replaceAll("^/+|/+$", ""));
            }
        }
        return sb.toString();
    }

    /**
     * Parses an S3 key into its component parts.
     *
     * @param key the S3 key to parse
     * @return an array of key parts, or empty array if key is null or empty
     */
    public static String[] parseKey(String key) {
        if (key == null || key.isEmpty()) {
            return new String[0];
        }
        return key.split(S3_DELIMITER);
    }

    /**
     * Validates an S3 key.
     *
     * <p>A valid S3 key must:</p>
     * <ul>
     *   <li>Not be null or empty</li>
     *   <li>Not exceed 1024 characters in length</li>
     *   <li>Not contain double slashes ("//")</li>
     *   <li>Not contain illegal characters: \ ? * < > | : "</li>
     * </ul>
     *
     * @param key the S3 key to validate
     * @return true if the key is valid, false otherwise
     */
    public static boolean isValidKey(String key) {
        if (key == null || key.isEmpty()) {
            return false;
        }
        if (key.length() > 1024) {
            return false;
        }
        if (key.contains("//")) {
            return false;
        }
        // Check for illegal characters
        return !key.matches(".*[\\\\?*<>|:\"].*");
    }

}