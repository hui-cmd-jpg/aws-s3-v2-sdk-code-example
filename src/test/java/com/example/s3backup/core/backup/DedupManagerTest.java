package com.example.s3backup.core.backup;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.s3backup.core.s3Operation.IS3TargetOperations;
import com.example.s3backup.core.s3Operation.ObjectMetadata;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

class DedupManagerTest {

    @Mock
    private IS3TargetOperations mockTarget;

    private DedupManager dedupManager;

    private String existingMetadata;

    @BeforeEach
    void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);
        existingMetadata = "{\"existing-block\":{\"dumpId\":\"existing-block\",\"md5\":\"abc123\",\"storage-path\":\"dumps/existing-block\",\"size\":1024,\"reference-count\":1},\"block-002\":{\"dumpId\":\"dump-xyz-789\",\"md5\":\"a3b2c1d0e9f8g7h6i5j4k3l2m1n0o9p8\",\"storage-path\":\"dumps/data/block-002\",\"size\":2048,\"reference-count\":2}}";
        when(mockTarget.doesObjectExist(eq("dedup/reference-index.json"))).thenReturn(true);
        when(mockTarget.getObjectAsString(eq("dedup/reference-index.json"))).thenReturn(existingMetadata);
        dedupManager = new DedupManager(mockTarget);
    }

    @Test
    void testDedupDump_WhenNewUploads() throws Exception {
        String dumpKey = "dumps/block-001";
        String md5 = "abc123-new";

        String result = dedupManager.dedupDump(dumpKey, md5);

        assertEquals(dumpKey, result);
        verify(mockTarget, times(2)).post(anyString(), anyString(), anyString());
    }

    @Test
    void testDedupDump_WhenExistingReuses() throws Exception {
        String dumpKey = "dumps/block-001";
        String md5 = "abc123";


        when(mockTarget.doesObjectExist("dumps/block-001.metadata.json")).thenReturn(true);


        String result = dedupManager.dedupDump(dumpKey, md5);

        assertEquals("dumps/existing-block", result);
        verify(mockTarget, never()).post(contains("dumps/block-001"), anyString(), anyString());
    }

    @Test
    void testIncrementReference_UpdatesCount() throws Exception {
        String dumpKey = "dumps/block-001";
        String md5 = "abc123";

        when(mockTarget.doesObjectExist("dumps/block-001.metadata.json")).thenReturn(true);
        when(mockTarget.doesObjectExist(eq("dedup/reference-index.json"))).thenReturn(true);
        when(mockTarget.getObjectAsString(eq("dedup/reference-index.json"))).thenReturn(existingMetadata);
        dedupManager.dedupDump(dumpKey, md5);
        // 创建一个用于捕获 post 方法第二个参数（JSON body）的 ArgumentCaptor
        ArgumentCaptor<String> jsonBodyCaptor = ArgumentCaptor.forClass(String.class);
        verify(mockTarget, times(1)).post(
            eq("dedup/reference-index.json"),
            jsonBodyCaptor.capture(),
            anyString()
        );

        // 从 captor 中获取实际被传递的 JSON 字符串
        String actualPostedJson = jsonBodyCaptor.getValue();

        // **对捕获到的 JSON 进行健壮的断言**
        // 这是比 contains() 好得多的方法
        ObjectMapper mapper = new ObjectMapper();
        JsonNode rootNode = mapper.readTree(actualPostedJson);

        // 验证 "existing-block" 节点下的 reference-count 字段是否确实被更新为了 2
        assertTrue(rootNode.has("existing-block"), "JSON should still contain existing-block");
        JsonNode blockNode = rootNode.get("existing-block");

        assertEquals(
            2,
            blockNode.get("reference-count").asInt(),
            "The reference-count for 'existing-block' should have been incremented to 2"
        );
    }


    @Test
    void testDedupDump_WithInputStream_UploadsNewDump() throws Exception {
        // 准备测试数据
        String dumpKey = "dumps/block-001";
        String md5 = "abc123def456";
        String testContent = "This is test content for the dump";
        long size = testContent.getBytes().length;
        InputStream contentStream = new ByteArrayInputStream(testContent.getBytes());

        // 执行被测试方法
        String result = dedupManager.dedupDump(dumpKey, contentStream, size, md5);

        // 验证返回结果
        assertEquals(dumpKey, result);

        // 验证上传内容到 S3 被调用
        ArgumentCaptor<InputStream> contentCaptor = ArgumentCaptor.forClass(InputStream.class);
        ArgumentCaptor<ObjectMetadata> metadataCaptor = ArgumentCaptor.forClass(ObjectMetadata.class);
        verify(mockTarget, times(1)).post(eq(dumpKey), contentCaptor.capture(), metadataCaptor.capture());

        // 验证上传的 metadata 属性
        ObjectMetadata capturedMetadata = metadataCaptor.getValue();
        assertEquals(size, capturedMetadata.contentLength());
        assertEquals("application/octet-stream", capturedMetadata.contentType());
        assertEquals(md5, capturedMetadata.contentMD5());

        // 验证 metadata 文件被上传
        String metadataKey = dumpKey + ".metadata.json";
        ArgumentCaptor<String> metadataJsonCaptor = ArgumentCaptor.forClass(String.class);
        verify(mockTarget, times(1)).post(eq(metadataKey), metadataJsonCaptor.capture(), eq("application/json"));

        // 验证 reference index 被保存
        verify(mockTarget, times(1)).post(eq("dedup/reference-index.json"), anyString(), eq("application/json"));
    }


    @Test
    void testDedupDump_WithInputStream_ReusesExistingDump() throws Exception {
        String dumpKey = "dumps/block-001";
        String md5 = "abc123"; // 与 setUp 中 existingMetadata 的 md5 相同
        String testContent = "Different content";
        long size = testContent.getBytes().length;
        InputStream contentStream = new ByteArrayInputStream(testContent.getBytes());

        when(mockTarget.doesObjectExist("dumps/block-001.metadata.json")).thenReturn(true);

        String result = dedupManager.dedupDump(dumpKey, contentStream, size, md5);

        // 应该返回已存在的 dump key
        assertEquals("dumps/existing-block", result);

        // 不应该上传新内容
        verify(mockTarget, never()).post(eq(dumpKey), any(InputStream.class), any(ObjectMetadata.class));

        // 创建一个用于捕获 post 方法第二个参数（JSON body）的 ArgumentCaptor
        ArgumentCaptor<String> jsonBodyCaptor = ArgumentCaptor.forClass(String.class);
        // 应该更新引用计数
        verify(mockTarget, times(1)).post(contains("dedup/reference-index.json"),
            jsonBodyCaptor.capture(),
            eq("application/json"));
        // 从 captor 中获取实际被传递的 JSON 字符串
        String actualPostedJson = jsonBodyCaptor.getValue();

        // **对捕获到的 JSON 进行健壮的断言**
        // 这是比 contains() 好得多的方法
        ObjectMapper mapper = new ObjectMapper();
        JsonNode rootNode = mapper.readTree(actualPostedJson);

        // 验证 "existing-block" 节点下的 reference-count 字段是否确实被更新为了 2
        assertTrue(rootNode.has("existing-block"), "JSON should still contain existing-block");
        JsonNode blockNode = rootNode.get("existing-block");

        assertEquals(
            2,
            blockNode.get("reference-count").asInt(),
            "The reference-count for 'existing-block' should have been incremented to 2"
        );
    }
}