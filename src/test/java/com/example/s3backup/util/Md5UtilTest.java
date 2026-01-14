package com.example.s3backup.util;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class Md5UtilTest {

    @Test
    void testCalculateMd5_String() {
        String testString = "Hello, World!";
        String md5 = Md5Util.calculateMd5(testString);
        
        assertNotNull(md5);
        assertEquals(32, md5.length());
        
        // Verify consistency
        String md5Second = Md5Util.calculateMd5(testString);
        assertEquals(md5, md5Second);
    }

    @Test
    void testCalculateMd5_InputStream() throws Exception {
        String testString = "Test data for MD5";
        ByteArrayInputStream inputStream = new ByteArrayInputStream(
                testString.getBytes(StandardCharsets.UTF_8)
        );
        
        String md5 = Md5Util.calculateMd5(inputStream);
        
        assertNotNull(md5);
        assertEquals(32, md5.length());
    }

    @Test
    void testCalculateMd5_ByteArray() {
        byte[] testData = "Byte array test data".getBytes(StandardCharsets.UTF_8);
        String md5 = Md5Util.calculateMd5(testData);
        
        assertNotNull(md5);
        assertEquals(32, md5.length());
    }

    @Test
    void testCalculateMd5_DifferentInputsProduceDifferentHashes() {
        String string1 = "First string";
        String string2 = "Second string";
        
        String md51 = Md5Util.calculateMd5(string1);
        String md52 = Md5Util.calculateMd5(string2);
        
        assertNotEquals(md51, md52);
    }

    @Test
    void testCalculateMd5_SameInputProducesSameHash() {
        String testString = "Consistent test string";
        
        String md51 = Md5Util.calculateMd5(testString);
        String md52 = Md5Util.calculateMd5(testString);
        
        assertEquals(md51, md52);
    }
}