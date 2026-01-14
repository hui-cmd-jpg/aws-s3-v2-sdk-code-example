package com.example.s3backup.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import java.io.File;
import java.io.IOException;

/**
 * Utility class for JSON and YAML serialization and deserialization.
 * 
 * <p>This class provides static methods for converting objects to and from JSON
 * and YAML strings and files. It uses Jackson's ObjectMapper for serialization
 * with indentation enabled for readability.</p>
 */
public class JsonUtil {
    /** ObjectMapper for JSON serialization with indentation enabled */
    private static final ObjectMapper objectMapper = new ObjectMapper();
    /** ObjectMapper for YAML serialization */
    private static final ObjectMapper yamlMapper = new ObjectMapper(new YAMLFactory());

    static {
        // Enable pretty-printing for JSON output
        objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
    }

    /**
     * Serializes an object to a JSON string.
     * 
     * @param obj the object to serialize
     * @return the JSON string representation
     * @throws IOException if serialization fails
     */
    public static String toJson(Object obj) throws IOException {
        return objectMapper.writeValueAsString(obj);
    }

    /**
     * Deserializes a JSON string to an object of the specified type.
     * 
     * @param json the JSON string to deserialize
     * @param clazz the class of the object to create
     * @param <T> the type of the object
     * @return the deserialized object
     * @throws IOException if deserialization fails
     */
    public static <T> T fromJson(String json, Class<T> clazz) throws IOException {
        return objectMapper.readValue(json, clazz);
    }

    /**
     * Serializes an object and writes it to a JSON file.
     * 
     * @param obj the object to serialize
     * @param filePath the path to the file to write
     * @throws IOException if writing the file fails
     */
    public static void writeJsonFile(Object obj, String filePath) throws IOException {
        objectMapper.writeValue(new File(filePath), obj);
    }

    /**
     * Reads a JSON file and deserializes it to an object of the specified type.
     * 
     * @param filePath the path to the JSON file to read
     * @param clazz the class of the object to create
     * @param <T> the type of the object
     * @return the deserialized object
     * @throws IOException if reading or deserialization fails
     */
    public static <T> T readJsonFile(String filePath, Class<T> clazz) throws IOException {
        return objectMapper.readValue(new File(filePath), clazz);
    }

    /**
     * Serializes an object to a YAML string.
     * 
     * @param obj the object to serialize
     * @return the YAML string representation
     * @throws IOException if serialization fails
     */
    public static String toYaml(Object obj) throws IOException {
        return yamlMapper.writeValueAsString(obj);
    }

    /**
     * Deserializes a YAML string to an object of the specified type.
     * 
     * @param yaml the YAML string to deserialize
     * @param clazz the class of the object to create
     * @param <T> the type of the object
     * @return the deserialized object
     * @throws IOException if deserialization fails
     */
    public static <T> T fromYaml(String yaml, Class<T> clazz) throws IOException {
        return yamlMapper.readValue(yaml, clazz);
    }

    /**
     * Reads a YAML file and deserializes it to an object of the specified type.
     * 
     * @param filePath the path to the YAML file to read
     * @param clazz the class of the object to create
     * @param <T> the type of the object
     * @return the deserialized object
     * @throws IOException if reading or deserialization fails
     */
    public static <T> T readYamlFile(String filePath, Class<T> clazz) throws IOException {
        return yamlMapper.readValue(new File(filePath), clazz);
    }
}