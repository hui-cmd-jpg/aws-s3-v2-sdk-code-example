package com.example.s3backup.core.backup;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.mockito.Mockito.*;

import com.example.s3backup.core.s3Operation.AwsS3Target;

import java.io.FileInputStream;
import java.io.InputStream;

class BackupCommandTest {

    @Mock
    private AwsS3Target mockTarget;

    @Mock
    private DedupManager mockDedupManager;

    private BackupCommand backupCommand;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        backupCommand = new BackupCommand(mockTarget, mockDedupManager);
    }

    @Test
    void testActionBackup_ExecutesBackupWorkflow() throws Exception {
        BackupRequest request = new BackupRequest("backup-001", "TestVM", "gen-001");

        java.nio.file.Path vmxPath = java.nio.file.Files.createTempFile("test", ".vmx");
        java.nio.file.Files.writeString(vmxPath, "config.version = \"8\"");
        request.setVmxPath(vmxPath.toString());

        java.nio.file.Path diskPath = java.nio.file.Files.createTempFile("test", ".bin");
        java.nio.file.Files.writeString(diskPath, "test data");
        DiskBlock block = new DiskBlock("block-001", diskPath.toString(), 0, 8);
        request.setDiskBlocks(java.util.List.of(block));

        // 修复：mock 正确的方法签名（4个参数版本）
        when(mockDedupManager.dedupDump(anyString(), isA(InputStream.class), anyLong(), anyString()))
            .thenReturn("block-001");

        backupCommand.actionBackup(request);

        verify(mockTarget, times(1)).open();
        verify(mockTarget, times(1)).post(anyString(), anyString(), eq("text/vmx"));
        verify(mockTarget, times(1)).post(anyString(), anyString(), eq("application/json"));

        // 修复：验证正确的方法签名（4个参数版本）
        verify(mockDedupManager, times(1)).dedupDump(
            eq("generations/gen-001/dumps/block-001"),
            any(InputStream.class),
            anyLong(),
            anyString()
        );

        java.nio.file.Files.deleteIfExists(vmxPath);
        java.nio.file.Files.deleteIfExists(diskPath);
    }

    @Test
    void testPostGenerationProfile_UploadsVmx() throws Exception {
        java.nio.file.Path vmxPath = java.nio.file.Files.createTempFile("test", ".vmx");
        java.nio.file.Files.writeString(vmxPath, "config.version = \"8\"");

        BackupCommand backup = new BackupCommand(mockTarget, mockDedupManager);

        // 初始化 generationConfig 字段
        java.lang.reflect.Field generationConfigField = BackupCommand.class.getDeclaredField("generationConfig");
        generationConfigField.setAccessible(true);
        generationConfigField.set(backup, new com.example.s3backup.model.GenerationConfig(
            "gen-001",
            new com.example.s3backup.model.BackupMetadata("backup-001", "TestVM")
        ));

        java.lang.reflect.Method method = BackupCommand.class.getDeclaredMethod(
            "postGenerationProfile", String.class, String.class
        );
        method.setAccessible(true);

        method.invoke(backup, vmxPath.toString(), "gen-001");

        verify(mockTarget, times(1)).post(
            contains("gen-001/config/"),
            contains("config.version"),
            eq("text/vmx")
        );

        java.nio.file.Files.deleteIfExists(vmxPath);
    }

    @Test
    void testClosePostDump_UploadsDiskBlock() throws Exception {
        java.nio.file.Path diskPath = java.nio.file.Files.createTempFile("test", ".bin");
        java.nio.file.Files.writeString(diskPath, "test data");
        DiskBlock block = new DiskBlock("block-001", diskPath.toString(), 0, 8);

        when(mockDedupManager.dedupDump(anyString(), isA(InputStream.class), anyLong(), anyString())).thenReturn("block-001");

        BackupCommand backup = new BackupCommand(mockTarget, mockDedupManager);
        // 初始化 generationConfig 字段
        java.lang.reflect.Field generationConfigField = BackupCommand.class.getDeclaredField("generationConfig");
        generationConfigField.setAccessible(true);
        generationConfigField.set(backup, new com.example.s3backup.model.GenerationConfig(
            "gen-001",
            new com.example.s3backup.model.BackupMetadata("backup-001", "TestVM")
        ));
        java.lang.reflect.Method method = BackupCommand.class.getDeclaredMethod(
            "closePostDump", DiskBlock.class, String.class
        );
        method.setAccessible(true);

        method.invoke(backup, block, "gen-001");

        verify(mockDedupManager, times(1)).dedupDump(endsWith("block-001"), any(FileInputStream.class),
            anyLong(),
            anyString());

        java.nio.file.Files.deleteIfExists(diskPath);
    }
}