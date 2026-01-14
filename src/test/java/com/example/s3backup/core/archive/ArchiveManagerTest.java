package com.example.s3backup.core.archive;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ArchiveManagerTest {

    @Mock
    private com.example.s3backup.core.s3Operation.IS3TargetOperations mockTarget;

    private ArchiveManager archiveManager;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        archiveManager = new ArchiveManager(mockTarget);
    }

    @Test
    void testCreateArchive_UploadsConfig() throws Exception {
        String archiveName = "test-archive";
        com.example.s3backup.model.GenerationConfig config = new com.example.s3backup.model.GenerationConfig();
        config.setGenerationId("gen-001");

        archiveManager.createArchive(archiveName, config);

        verify(mockTarget, times(1)).post(
            eq("archives/" + archiveName + "/generation-config.json"),
            anyString(),
            eq("application/json")
        );
    }

    @Test
    void testQueryArchive_ReturnsTrueWhenExists() throws Exception {
        String archiveName = "test-archive";
        when(mockTarget.doesObjectExist("archives/" + archiveName + "/generation-config.json"))
            .thenReturn(true);

        boolean result = archiveManager.queryArchive(archiveName);

        assertTrue(result);
    }

    @Test
    void testQueryArchive_ReturnsFalseWhenNotExists() throws Exception {
        String archiveName = "non-existent-archive";
        when(mockTarget.doesObjectExist("archives/" + archiveName + "/generation-config.json"))
            .thenReturn(false);

        boolean result = archiveManager.queryArchive(archiveName);

        assertFalse(result);
    }

    @Test
    void testDeleteArchive_RemovesAllFiles() throws Exception {
        String archiveName = "test-archive";

        archiveManager.deleteArchive(archiveName);

        verify(mockTarget, times(1)).deleteFolder(eq("archives/" + archiveName + "/"));
    }
}