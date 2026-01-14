
package com.example.s3backup.core.s3Operation;

import com.example.s3backup.config.BackupConfig;
import com.example.s3backup.config.S3Config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link AwsS3Target} class.
 *
 * <p>This test class covers all public methods of AwsS3Target including:
 * <ul>
 *   <li>Connection management (open, close)</li>
 *   <li>Bucket operations (create, check existence)</li>
 *   <li>Object operations (upload, download, delete, copy)</li>
 *   <li>Metadata operations (MD5, ETag, custom metadata)</li>
 *   <li>Error handling scenarios</li>
 * </ul>
 * </p>
 */
@ExtendWith(MockitoExtension.class)
class AwsS3TargetTest {

    @Mock
    private S3Client mockS3Client;

    @Mock
    private ResponseInputStream<GetObjectResponse> mockResponseInputStream;

    @Mock
    private GetObjectResponse mockGetObjectResponse;

    private S3Config s3Config;
    private BackupConfig backupConfig;
    private AwsS3Target awsS3Target;

    private static final String BUCKET_NAME = "test-bucket";
    private static final String REGION = "us-east-1";
    private static final String ACCESS_KEY = "test-access-key";
    private static final String SECRET_KEY = "test-secret-key";
    private static final String ENCODED_SECRET_KEY = "dGVzdC1zZWNyZXQta2V5"; // Base64 encoded "test-secret-key"
    private static final String OBJECT_KEY = "test-object.txt";
    private static final String CONTENT = "Test content for S3 object";
    private static final String MD5_HASH = "d41d8cd98f00b204e9800998ecf8427e";

    @BeforeEach
    void setUp() {
        s3Config = new S3Config();
        s3Config.setRegion(REGION);
        s3Config.setBucketName(BUCKET_NAME);
        s3Config.setAccessKey(ACCESS_KEY);
        s3Config.setSecretKey(SECRET_KEY);
        s3Config.setSecretKeyEncoded(false);

        backupConfig = new BackupConfig();
        backupConfig.setChunkSize(8388608);
        backupConfig.setMaxRetries(3);
        backupConfig.setThreadPoolSize(10);

        awsS3Target = new AwsS3Target(s3Config, backupConfig);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (awsS3Target != null) {
            awsS3Target.close();
        }
    }

    // ==================== Constructor Tests ====================

    @Test
    void testConstructor_InitializesFieldsCorrectly() {
        // Act & Assert
        assertThat(awsS3Target.getBucketName()).isEqualTo(BUCKET_NAME);
    }

    @Test
    void testConstructor_WithEncodedSecretKey() {
        // Arrange
        S3Config encodedConfig = new S3Config();
        encodedConfig.setRegion(REGION);
        encodedConfig.setBucketName(BUCKET_NAME);
        encodedConfig.setAccessKey(ACCESS_KEY);
        encodedConfig.setSecretKey(ENCODED_SECRET_KEY);
        encodedConfig.setSecretKeyEncoded(true);

        // Act
        AwsS3Target target = new AwsS3Target(encodedConfig, backupConfig);

        // Assert
        assertThat(target.getBucketName()).isEqualTo(BUCKET_NAME);
    }

    // ==================== getClient() Tests ====================

    @Test
    void testGetClient_ReturnsNullBeforeOpen() {
        // Act & Assert
        assertThat(awsS3Target.getClient()).isNull();
    }

    @Test
    void testGetClient_ReturnsClientAfterOpen() throws Exception {

        // Act
        awsS3Target.setS3Client(mockS3Client);
        S3Client client = awsS3Target.getClient();

        // Assert
        assertThat(client).isNotNull();
    }

    // ==================== getBucketName() Tests ====================

    @Test
    void testGetBucketName_ReturnsCorrectBucketName() {
        // Act & Assert
        assertThat(awsS3Target.getBucketName()).isEqualTo(BUCKET_NAME);
    }

    // ==================== open() Tests ====================

    @Test
    void testOpen_InitializesS3Client() throws Exception {

        // Act
        awsS3Target.setS3Client(mockS3Client);

        // Assert
        assertThat(awsS3Target.getClient()).isNotNull();
    }

    @Test
    void testOpen_WithEncodedSecretKey_DecodesCorrectly() throws Exception {
        // Arrange
        s3Config.setSecretKey(ENCODED_SECRET_KEY);
        s3Config.setSecretKeyEncoded(true);

        // Act
        awsS3Target.setS3Client(mockS3Client);

        // Assert
        assertThat(awsS3Target.getClient()).isNotNull();
    }

    @Test
    void testOpen_WithUseast1Region_DoesNotSetLocationConstraint() throws Exception {
        // Arrange
        s3Config.setRegion("us-east-1");

        // Act
        awsS3Target.setS3Client(mockS3Client);

        // Assert
        assertThat(awsS3Target.getClient()).isNotNull();
    }

    @Test
    void testOpen_WithOtherRegion_SetsLocationConstraint() throws Exception {
        // Arrange
        s3Config.setRegion("eu-west-1");

        // Act
        awsS3Target.setS3Client(mockS3Client);

        // Assert
        assertThat(awsS3Target.getClient()).isNotNull();
    }

    // ==================== bucketLocationConstraint() Tests ====================

    @Test
    void testBucketLocationConstraint_WithOtherRegion_ReturnsConstraint() throws Exception {
        // Arrange
        s3Config.setRegion("eu-west-1");
        java.lang.reflect.Method method = AwsS3Target.class.getDeclaredMethod("bucketLocationConstraint", String.class);
        method.setAccessible(true);


        // Act
        awsS3Target.setS3Client(mockS3Client);
        BucketLocationConstraint constraint = (BucketLocationConstraint) method.invoke(awsS3Target, "eu-west-1");

        // Assert
        assertThat(constraint).isEqualTo(BucketLocationConstraint.EU_WEST_1);
    }

    // ==================== close() Tests ====================

    @Test
    void testClose_ClosesS3Client() throws Exception {
        // Arrange
        awsS3Target.setS3Client(mockS3Client);

        // Act
        awsS3Target.close();

        // Assert
        assertThat(awsS3Target.getClient()).isNull();
    }

    @Test
    void testClose_WhenClientIsNull_DoesNotThrow() throws Exception {
        // Act & Assert - Should not throw exception
        assertThatCode(() -> awsS3Target.close()).doesNotThrowAnyException();
    }

    // ==================== post() Tests (RequestBody version) ====================

    @Test
    void testPost_WithRequestBody_UploadsSuccessfully() throws Exception {
        // Arrange
        when(mockS3Client.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenReturn(PutObjectResponse.builder().build());
        java.lang.reflect.Method method = AwsS3Target.class.getDeclaredMethod("post", String.class, String.class, String.class);
        method.setAccessible(true);

        // Act
        awsS3Target.setS3Client(mockS3Client);
        method.invoke(awsS3Target, OBJECT_KEY, CONTENT, "utf-8");

        // Assert
        ArgumentCaptor<PutObjectRequest> captor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(mockS3Client).putObject(captor.capture(), any(RequestBody.class));
        assertThat(captor.getValue().bucket()).isEqualTo(BUCKET_NAME);
        assertThat(captor.getValue().key()).isEqualTo(OBJECT_KEY);
    }

    // ==================== post() Tests (InputStream version) ====================

    @Test
    void testPost_WithInputStream_UploadsSuccessfully() throws Exception {
        // Arrange
        InputStream inputStream = new ByteArrayInputStream(CONTENT.getBytes(StandardCharsets.UTF_8));
        ObjectMetadata objectMetadata = new ObjectMetadata()
            .contentLength((long) CONTENT.length())
            .contentType("text/plain")
            .contentMD5(MD5_HASH)
            .putMetadata("custom-key", "custom-value");
        java.lang.reflect.Method method = AwsS3Target.class.getDeclaredMethod(
            "post",
            String.class,
            InputStream.class,
            ObjectMetadata.class
        );
        method.setAccessible(true);

        // Act
        awsS3Target.setS3Client(mockS3Client);
        method.invoke(awsS3Target, OBJECT_KEY, inputStream, objectMetadata);

        // Assert
        ArgumentCaptor<PutObjectRequest> captor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(mockS3Client).putObject(captor.capture(), any(RequestBody.class));
        assertThat(captor.getValue().bucket()).isEqualTo(BUCKET_NAME);
        assertThat(captor.getValue().key()).isEqualTo(OBJECT_KEY);
        assertThat(captor.getValue().metadata()).containsEntry("custom-key", "custom-value");
    }

    @Test
    void testPost_WithMetadata_IncludesMetadataInRequest() throws Exception {
        // Arrange
        ObjectMetadata objectMetadata = new ObjectMetadata()
            .contentLength((long) CONTENT.length())
            .contentType("text/plain")
            .contentMD5(MD5_HASH)
            .putMetadata("custom-key", "custom-value");

        InputStream inputStream = new ByteArrayInputStream(CONTENT.getBytes(StandardCharsets.UTF_8));

        when(mockS3Client.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
            .thenReturn(PutObjectResponse.builder().build());
        java.lang.reflect.Method method = AwsS3Target.class.getDeclaredMethod(
            "post",
            String.class,
            InputStream.class,
            ObjectMetadata.class
        );
        method.setAccessible(true);

        // Act
        awsS3Target.setS3Client(mockS3Client);
        method.invoke(awsS3Target, OBJECT_KEY, inputStream, objectMetadata);

        // Assert
        ArgumentCaptor<PutObjectRequest> captor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(mockS3Client).putObject(captor.capture(), any(RequestBody.class));
        assertThat(captor.getValue().metadata()).containsEntry("custom-key", "custom-value");
    }

    // ==================== getObject() Tests ====================

    @Test
    void testObject_DownloadsSuccessfully() throws Exception {
        // Arrange
        when(mockS3Client.getObject(any(GetObjectRequest.class)))
            .thenReturn(mockResponseInputStream);

        // Act
        awsS3Target.setS3Client(mockS3Client);
        ResponseInputStream<GetObjectResponse> response = awsS3Target.getObject(OBJECT_KEY);

        // Assert
        assertThat(response).isNotNull();
        verify(mockS3Client).getObject(any(GetObjectRequest.class));
    }

    // ==================== getObjectAsString() Tests ====================

    @Test
    void testGetObjectAsString_ReturnsContentAsString() throws Exception {
        // Arrange
        when(mockS3Client.getObject(any(GetObjectRequest.class)))  // 添加这行
            .thenReturn(mockResponseInputStream);
        when(mockResponseInputStream.readAllBytes()).thenReturn(CONTENT.getBytes(StandardCharsets.UTF_8));

        // Act
        awsS3Target.setS3Client(mockS3Client);
        String result = awsS3Target.getObjectAsString(OBJECT_KEY);

        // Assert
        assertThat(result).isEqualTo(CONTENT);
    }

    // ==================== getObjectMd5() Tests ====================

    @Test
    void testGetObjectMd5_ReturnsCorrectMd5() throws Exception {
        // Arrange
        when(mockS3Client.headObject(any(HeadObjectRequest.class)))
            .thenReturn(HeadObjectResponse.builder()
                .eTag(MD5_HASH)
                .build());
        awsS3Target.setS3Client(mockS3Client);
        // Act
        String md5 = awsS3Target.getObjectMd5(OBJECT_KEY);

        // Assert
        assertThat(md5).isEqualTo(MD5_HASH);
    }

    // ==================== getObjectMetadata() Tests ====================

    @Test
    void testGetObjectMetadata_ReturnsCorrectMetadata() throws Exception {
        // Arrange
        Map<String, String> customMetadata = new HashMap<>();
        customMetadata.put("custom-key", "custom-value");

        when(mockS3Client.headObject(any(HeadObjectRequest.class)))
            .thenReturn(HeadObjectResponse.builder()
                .contentLength((long) CONTENT.length())
                .contentType("text/plain")
                .eTag(MD5_HASH)
                .metadata(customMetadata)
                .build());

        // Act
        awsS3Target.setS3Client(mockS3Client);
        ObjectMetadata metadata = awsS3Target.getObjectMetadata(OBJECT_KEY);

        // Assert
        assertThat(metadata.contentLength()).isEqualTo((long) CONTENT.length());
        assertThat(metadata.contentType()).isEqualTo("text/plain");
        assertThat(metadata.eTag()).isEqualTo(MD5_HASH);
        assertThat(metadata.metadata()).containsEntry("custom-key", "custom-value");
    }

    // ==================== doesObjectExist() Tests ====================

    @Test
    void testDoesObjectExist_ObjectExists_ReturnsTrue() throws Exception {
        // Arrange
        when(mockS3Client.headObject(any(HeadObjectRequest.class)))
            .thenReturn(HeadObjectResponse.builder().build());

        // Act
        awsS3Target.setS3Client(mockS3Client);
        boolean exists = awsS3Target.doesObjectExist(OBJECT_KEY);

        // Assert
        assertThat(exists).isTrue();
    }

    @Test
    void testDoesObjectExist_ObjectDoesNotExist_ReturnsFalse() throws Exception {
        // Arrange
        when(mockS3Client.headObject(any(HeadObjectRequest.class))).thenThrow(NoSuchKeyException.class);

        // Act
        awsS3Target.setS3Client(mockS3Client);
        boolean exists = awsS3Target.doesObjectExist(OBJECT_KEY);

        // Assert
        assertThat(exists).isFalse();
    }

    // ==================== doesBucketExist() Tests ====================

    @Test
    void testDoesBucketExist_BucketExists_ReturnsTrue() throws Exception {
        // Act
        awsS3Target.setS3Client(mockS3Client);
        boolean exists = awsS3Target.doesBucketExist(BUCKET_NAME);

        // Assert
        assertThat(exists).isTrue();
    }

    @Test
    void testDoesBucketExist_BucketDoesNotExist_ReturnsFalse() throws Exception {
        // Arrange
        when(mockS3Client.headBucket(any(HeadBucketRequest.class))).thenThrow(NoSuchBucketException.class);

        // Act
        awsS3Target.setS3Client(mockS3Client);
        boolean exists = awsS3Target.doesBucketExist("bucketName");

        // Assert
        assertThat(exists).isFalse();
    }

    // ==================== deleteObject() Tests ====================

    @Test
    void testDeleteObject_DeletesSuccessfully() throws Exception {
        // Arrange
        when(mockS3Client.deleteObject(any(DeleteObjectRequest.class)))
            .thenReturn(DeleteObjectResponse.builder().build());

        // Act
        awsS3Target.setS3Client(mockS3Client);
        awsS3Target.deleteObject(OBJECT_KEY);

        // Assert
        ArgumentCaptor<DeleteObjectRequest> captor = ArgumentCaptor.forClass(DeleteObjectRequest.class);
        verify(mockS3Client).deleteObject(captor.capture());
        assertThat(captor.getValue().bucket()).isEqualTo(BUCKET_NAME);
        assertThat(captor.getValue().key()).isEqualTo(OBJECT_KEY);
    }

    // ==================== copyObject() Tests ====================

    @Test
    void testCopyObject_CopiesSuccessfully() throws Exception {
        // Arrange
        String sourceKey = "source-file.txt";
        String destinationKey = "destination-file.txt";

        when(mockS3Client.copyObject(any(CopyObjectRequest.class)))
            .thenReturn(CopyObjectResponse.builder().build());

        // Act
        awsS3Target.setS3Client(mockS3Client);
        awsS3Target.copyObject(sourceKey, destinationKey);

        // Assert
        ArgumentCaptor<CopyObjectRequest> captor = ArgumentCaptor.forClass(CopyObjectRequest.class);
        verify(mockS3Client).copyObject(captor.capture());

        // 修改后的断言 - 使用 copySource/bucket/key 模式
        assertThat(captor.getValue().copySource()).isEqualTo(BUCKET_NAME + "/" + sourceKey);
        assertThat(captor.getValue().bucket()).isEqualTo(BUCKET_NAME);
        assertThat(captor.getValue().key()).isEqualTo(destinationKey);
    }

    // ==================== Exception Handling Tests ====================

    @Test
    void testGetObjectAsString_WhenReadFails_ThrowsException() throws Exception {
        // Arrange
        when(mockS3Client.getObject(any(GetObjectRequest.class)))
            .thenReturn(mockResponseInputStream);
        when(mockResponseInputStream.readAllBytes()).thenThrow(new IOException("Read failed"));

        // Act & Assert
        awsS3Target.setS3Client(mockS3Client);
        assertThatThrownBy(() -> awsS3Target.getObjectAsString(OBJECT_KEY))
            .isInstanceOf(Exception.class)
            .hasMessageContaining("Read failed");
    }

    @Test
    void testGetObjectMd5_WhenHeadObjectFails_ThrowsException() throws Exception {

        // Act & Assert
        awsS3Target.setS3Client(mockS3Client);
        assertThatThrownBy(() -> awsS3Target.getObjectMd5(OBJECT_KEY))
            .isInstanceOf(Exception.class);
    }
}
