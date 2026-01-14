package com.example.s3backup.core.restore;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.s3backup.core.backup.DiskBlock;
import com.example.s3backup.util.Md5Util;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;

import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

class RestoreCommandTest {

    @Mock
    private com.example.s3backup.core.s3Operation.IS3TargetOperations mockTarget;

    private RestoreCommand restoreCommand;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        restoreCommand = new RestoreCommand(mockTarget);
    }

    @Test
    void testActionRestore_ExecutesRestoreWorkflow() throws Exception {
        RestoreRequest request = new RestoreRequest("gen-001", "/restore");
        request.setVmxKey("generations/gen-001/config/test.vmx");

        DiskBlock block = new DiskBlock("generations/gen-001/dumps/block-001", "/restore/block-001.bin");
        request.setDiskBlocks(java.util.List.of(block));

        String configJson = "{\"generation-id\":\"gen-001\"}";
        when(mockTarget.getObjectAsString("generations/gen-001/generation-config.json")).thenReturn(configJson);

        // 修复：添加对 VMX 文件下载的 mock
        String vmxContent = "config.version = \"8\"\nmemsize = 4096";
        when(mockTarget.getObjectAsString("generations/gen-001/config/test.vmx")).thenReturn(vmxContent);

        GetObjectResponse response = GetObjectResponse.builder().build();

        String testData = "test data";
        String testDataMd5 = Md5Util.calculateMd5(testData);

        when(mockTarget.getObject("generations/gen-001/dumps/block-001"))
            .thenAnswer(invocation -> {
                return new ResponseInputStream<>(response, new ByteArrayInputStream(testData.getBytes()));
            });

        when(mockTarget.getObjectMd5("generations/gen-001/dumps/block-001"))
            .thenReturn(testDataMd5);

        restoreCommand.actionRestore(request);

        verify(mockTarget, times(1)).open();
        verify(mockTarget, times(1)).getObjectAsString("generations/gen-001/generation-config.json");
        verify(mockTarget, times(1)).getObject("generations/gen-001/dumps/block-001");
    }

    @Test
    void testRestoreDiskBlock_WritesToDisk() throws Exception {
        java.nio.file.Path tempRestoreDir = java.nio.file.Files.createTempDirectory("restore");
        software.amazon.awssdk.services.s3.model.GetObjectResponse response =
            software.amazon.awssdk.services.s3.model.GetObjectResponse.builder().build();
        java.io.ByteArrayInputStream byteArrayInputStream = new java.io.ByteArrayInputStream("test data".getBytes());
        software.amazon.awssdk.core.ResponseInputStream<software.amazon.awssdk.services.s3.model.GetObjectResponse> inputStream =
            new software.amazon.awssdk.core.ResponseInputStream<>(response,byteArrayInputStream);

        java.nio.file.Path outputPath = tempRestoreDir.resolve("output.bin");
        DiskBlock block = new DiskBlock("test-key", outputPath.toString());

        java.lang.reflect.Method method = RestoreCommand.class.getDeclaredMethod(
            "restoreDiskBlock",
            software.amazon.awssdk.core.ResponseInputStream.class,
            com.example.s3backup.core.backup.DiskBlock.class
        );
        method.setAccessible(true);

        method.invoke(restoreCommand, inputStream, block);

        assertTrue(Files.exists(outputPath));
        String content = Files.readString(outputPath);
        assertEquals("test data", content);

        java.nio.file.Files.deleteIfExists(outputPath);
        java.nio.file.Files.deleteIfExists(tempRestoreDir);
    }

    @Test
    void testVerifyMd5_ValidationPasses() throws Exception {
        String testData = "test data";
        String md5 = com.example.s3backup.util.Md5Util.calculateMd5(testData.getBytes());

        software.amazon.awssdk.services.s3.model.GetObjectResponse response =
            software.amazon.awssdk.services.s3.model.GetObjectResponse.builder().build();
        java.io.ByteArrayInputStream byteArrayInputStream = new java.io.ByteArrayInputStream(testData.getBytes());
        software.amazon.awssdk.core.ResponseInputStream<software.amazon.awssdk.services.s3.model.GetObjectResponse> inputStream =
            new software.amazon.awssdk.core.ResponseInputStream<>(response,byteArrayInputStream);

        when(mockTarget.getObjectMd5(anyString())).thenReturn(md5);

        java.lang.reflect.Method method = RestoreCommand.class.getDeclaredMethod(
            "verifyMd5",
            software.amazon.awssdk.core.ResponseInputStream.class,
            String.class
        );
        method.setAccessible(true);

        assertDoesNotThrow(() -> method.invoke(restoreCommand, inputStream, md5));
    }

    @Test
    void testVerifyMd5_ValidationFails() throws Exception {
        String testData = "test data";
        String wrongMd5 = "wrong-md5";

        GetObjectResponse response =
            GetObjectResponse.builder().build();
        ByteArrayInputStream byteArrayInputStream = new ByteArrayInputStream(testData.getBytes());
        ResponseInputStream<GetObjectResponse> inputStream =
            new ResponseInputStream<>(response,byteArrayInputStream);

        when(mockTarget.getObjectMd5(anyString())).thenReturn(wrongMd5);

        java.lang.reflect.Method method = RestoreCommand.class.getDeclaredMethod(
            "verifyMd5",
            ResponseInputStream.class,
            String.class
        );
        method.setAccessible(true);

        // 修复：捕获 InvocationTargetException 并验证其 cause
        java.lang.reflect.InvocationTargetException ex = assertThrows(
            java.lang.reflect.InvocationTargetException.class,
            () -> method.invoke(restoreCommand, inputStream, wrongMd5)
        );

        // 验证 cause 是 IOException 并检查错误消息
        assertTrue(ex.getCause() instanceof java.io.IOException);
        assertTrue(ex.getCause().getMessage().contains("MD5 mismatch"));
    }
}