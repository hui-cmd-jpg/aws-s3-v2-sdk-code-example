# AWS S3 Virtualization Backup System

A robust and feature-rich backup system for virtual machines using AWS S3 as storage backend. This system supports backup, restore, and archive management with advanced features like deduplication, incremental backups, MD5 verification, and concurrent processing.

## Features

- **Full Backup & Restore**: Complete VM backup including configuration files (VMX, NVRAM) and disk data blocks
- **Incremental Backup**: Smart backup based on MD5 comparison to minimize storage and transfer
- **Data Deduplication**: Automatic deduplication using MD5 hashing to reduce storage costs
- **MD5 Verification**: Data integrity verification for all uploaded and downloaded files
- **Concurrent Processing**: Multi-threaded backup and restore for optimal performance
- **Archive Management**: Full lifecycle management of backup archives
- **Configurable**: YAML-based configuration with support for Base64 encoded credentials
- **Logging**: Comprehensive logging with Logback

## Technology Stack

- **Java**: JDK 11+
- **Build Tool**: Maven
- **AWS SDK**: AWS Java SDK 2.x
- **JSON Processing**: Jackson
- **Logging**: SLF4J + Logback
- **Testing**: JUnit 5 + Mockito
- **Utilities**: Apache Commons

## Project Structure

```
com.example.s3backup/
├── config/                    # Configuration classes
│   ├── S3Config.java         # AWS S3 configuration
│   └── BackupConfig.java     # Backup operation configuration
├── core/                      # Core functionality
│   ├── target/               # S3 operations
│   │   ├── IS3TargetOperations.java  # S3 operations interface
│   │   ├── AwsS3Target.java           # AWS S3 implementation
│   │   └── ObjectMetadata.java        # S3 object metadata model
│   ├── backup/               # Backup functionality
│   │   ├── BackupCommand.java         # Backup command executor
│   │   ├── BackupProcessor.java       # Concurrent backup processor
│   │   ├── DedupManager.java          # Data deduplication manager
│   │   ├── BackupRequest.java         # Backup request model
│   │   └── DiskBlock.java             # Disk block model
│   ├── restore/              # Restore functionality
│   │   ├── RestoreCommand.java        # Restore command executor
│   │   ├── RestoreProcessor.java      # Concurrent restore processor
│   │   ├── RestoreThread.java         # Restore worker thread
│   │   └── RestoreRequest.java        # Restore request model
│   └── archive/              # Archive management
│       ├── ArchiveManager.java        # Archive operations
│       └── ArchiveLifecycle.java      # Archive lifecycle management
├── model/                     # Data models
│   ├── BackupMetadata.java   # Backup metadata
│   ├── DumpMetadata.java     # Disk block metadata
│   └── GenerationConfig.java # Generation configuration
└── util/                      # Utility classes
    ├── Md5Util.java          # MD5 calculation utilities
    ├── JsonUtil.java         # JSON processing utilities
    └── S3Util.java           # S3 key utilities
```

**Important Notes:**

- `DiskBlock` is a **custom data model class** defined in this project (not part of AWS SDK). It represents a block of virtual disk data with metadata such as dump ID, file path, offset, and size.
- The project uses AWS SDK 2.x (`software.amazon.awssdk`), not the older AWS SDK 1.x (`com.amazonaws`).

## Quick Start

### Prerequisites

- Java 11 or higher
- Maven 3.6 or higher
- AWS Account with S3 access
- AWS Access Key and Secret Key

### Installation

1. Clone the repository:
```bash
git clone <repository-url>
cd s3backup
```

2. Build the project:
```bash
mvn clean install
```

### Configuration

Create or edit `src/main/resources/application.yml`:

```yaml
aws:
  s3:
    region: us-east-1
    bucket-name: your-backup-bucket
    access-key: YOUR_ACCESS_KEY
    secret-key: YOUR_SECRET_KEY
    # Set to true if secret-key is Base64 encoded
    secret-key-encoded: false

backup:
  chunk-size: 8388608  # 8MB
  max-retries: 3
  thread-pool-size: 10

dedup:
  enabled: true
  reference-count-file: dedup-references.json

logging:
  level:
    root: INFO
    com.example.s3backup: DEBUG
```

### Usage Example

#### Backup a Virtual Machine

```java
import com.example.s3backup.config.BackupConfig;
import com.example.s3backup.config.S3Config;
import com.example.s3backup.core.backup.*;
import com.example.s3backup.core.s3Operation.AwsS3Target;
import com.example.s3backup.util.JsonUtil;

public class BackupExample {
    public static void main(String[] args) throws Exception {
        // Load configuration
        S3Config s3Config = JsonUtil.readYamlFile("application.yml", S3Config.class);
        BackupConfig backupConfig = JsonUtil.readYamlFile("application.yml", BackupConfig.class);

        // Initialize S3 target
        AwsS3Target s3Target = new AwsS3Target(s3Config, backupConfig);

        // Create deduplication manager
        DedupManager dedupManager = new DedupManager(s3Target);

        // Create backup command
        BackupCommand backupCommand = new BackupCommand(s3Target, dedupManager);

        // Prepare backup request
        BackupRequest request = new BackupRequest();
        request.setBackupId("backup-20240101-001");
        request.setVmName("MyVirtualMachine");
        request.setGenerationId("gen-001");
        request.setVmxPath("/path/to/vm.vmx");
        request.setNvramPath("/path/to/nvram.nvram");
        request.setMd5Path("/path/to/md5.txt");

        // Add disk blocks
        List<DiskBlock> diskBlocks = new ArrayList<>();
        diskBlocks.add(new DiskBlock("block-001", "/path/to/disk-block-001.bin", 0, 8388608));
        diskBlocks.add(new DiskBlock("block-002", "/path/to/disk-block-002.bin", 8388608, 8388608));
        request.setDiskBlocks(diskBlocks);

        // Execute backup
        backupCommand.actionBackup(request);

        // Close connection
        s3Target.close();
    }
}
```

#### Restore a Virtual Machine

```java
import com.example.s3backup.config.BackupConfig;
import com.example.s3backup.config.S3Config;
import com.example.s3backup.core.restore.*;
import com.example.s3backup.core.s3Operation.AwsS3Target;
import com.example.s3backup.util.JsonUtil;

public class RestoreExample {
    public static void main(String[] args) throws Exception {
        // Load configuration
        S3Config s3Config = JsonUtil.readYamlFile("application.yml", S3Config.class);
        BackupConfig backupConfig = JsonUtil.readYamlFile("application.yml", BackupConfig.class);

        // Initialize S3 target
        AwsS3Target s3Target = new AwsS3Target(s3Config, backupConfig);

        // Create restore command
        RestoreCommand restoreCommand = new RestoreCommand(s3Target);

        // Prepare restore request
        RestoreRequest request = new RestoreRequest();
        request.setGenerationId("gen-001");
        request.setOutputDir("/restore/output/directory");
        request.setVmxKey("generations/gen-001/config/vm.vmx");
        request.setNvramKey("generations/gen-001/config/nvram.nvram");

        // Add disk blocks to restore
        // Note: For restore, use DiskBlock(s3Key, outputPath)
        List<DiskBlock> diskBlocks = new ArrayList<>();
        diskBlocks.add(new DiskBlock("generations/gen-001/dumps/block-001",
            "/restore/output/disk-block-001.bin"));
        request.setDiskBlocks(diskBlocks);

        // Execute restore
        restoreCommand.actionRestore(request);

        // Close connection
        s3Target.close();
    }
}
```

#### Archive Management

```java
import com.example.s3backup.config.BackupConfig;
import com.example.s3backup.config.S3Config;
import com.example.s3backup.core.archive.ArchiveManager;
import com.example.s3backup.core.archive.ArchiveLifecycle;
import com.example.s3backup.core.s3Operation.AwsS3Target;
import com.example.s3backup.model.GenerationConfig;
import com.example.s3backup.util.JsonUtil;

public class ArchiveExample {
    public static void main(String[] args) throws Exception {
        // Initialize components
        S3Config s3Config = JsonUtil.readYamlFile("application.yml", S3Config.class);
        BackupConfig backupConfig = JsonUtil.readYamlFile("application.yml", BackupConfig.class);
        AwsS3Target s3Target = new AwsS3Target(s3Config, backupConfig);

        ArchiveManager archiveManager = new ArchiveManager(s3Target);
        ArchiveLifecycle lifecycle = new ArchiveLifecycle(archiveManager);

        // Create archive
        GenerationConfig config = new GenerationConfig();
        config.setGenerationId("gen-001");
        archiveManager.createArchive("archive-001", config);

        // Query archive
        boolean exists = archiveManager.queryArchive("archive-001");
        System.out.println("Archive exists: " + exists);

        // List all archives
        List<String> archives = lifecycle.listArchives();
        System.out.println("Archives: " + archives);

        // Delete archive
        archiveManager.deleteArchive("archive-001");

        s3Target.close();
    }
}
```

## API Documentation

### IS3TargetOperations Interface

Defines the contract for S3 operations:

```java
public interface IS3TargetOperations {
    void open() throws Exception;
    void close() throws Exception;
    void post(String key, InputStream content, ObjectMetadata metadata) throws Exception;
    void post(String key, String content, String contentType) throws Exception;
    S3Object getObject(String key) throws Exception;
    String getObjectAsString(String key) throws Exception;
    String getObjectMd5(String key) throws Exception;
    ObjectMetadata getObjectMetadata(String key) throws Exception;
    boolean doesObjectExist(String key) throws Exception;
    boolean doesBucketExist(String bucketName) throws Exception;
    void deleteObject(String key) throws Exception;
    void deleteFolder(String prefix) throws Exception;
    void copyObject(String sourceKey, String destinationKey) throws Exception;
}
```

### Key Classes

- **AwsS3Target**: AWS S3 implementation of IS3TargetOperations
- **BackupCommand**: Executes backup operations
- **RestoreCommand**: Executes restore operations
- **DedupManager**: Manages data deduplication
- **ArchiveManager**: Manages backup archives
- **ArchiveLifecycle**: Manages archive lifecycle
- **DiskBlock**: Represents a block of virtual disk data (custom model class)

### Data Models

**DiskBlock** - Custom model class (NOT from AWS SDK):
- `dumpId`: Unique identifier for the disk block dump (used in backup)
- `filePath`: Local file path of the disk block data (used in backup)
- `s3Key`: S3 key for restore operations (used in restore)
- `outputPath`: Output path for restore operations (used in restore)
- `offset`: Byte offset where this block starts in the virtual disk (used in backup)
- `size`: Size of the disk block in bytes (used in backup)

This class is used to represent chunks of virtual disk data during backup and restore operations. It's defined in `com.example.s3backup.core.backup.DiskBlock` and is part of this project's domain model.

**Usage in Backup:**
```java
// For backup: use constructor with dumpId, filePath, offset, size
DiskBlock block = new DiskBlock("block-001", "/path/to/disk-block-001.bin", 0, 8388608);
```

**Usage in Restore:**
```java
// For restore: use constructor with s3Key and outputPath
DiskBlock block = new DiskBlock("generations/gen-001/dumps/block-001", "/restore/output/disk-block-001.bin");
```

**Note:** This is a custom POJO class created specifically for this backup system. It is not part of the AWS SDK or any third-party library.

## Configuration Options

### AWS S3 Configuration

| Property | Description | Default |
|----------|-------------|---------|
| aws.s3.region | AWS region | - |
| aws.s3.bucket-name | S3 bucket name | - |
| aws.s3.access-key | AWS access key | - |
| aws.s3.secret-key | AWS secret key | - |
| aws.s3.secret-key-encoded | Is secret key Base64 encoded? | false |

### Backup Configuration

| Property | Description | Default |
|----------|-------------|---------|
| backup.chunk-size | Upload chunk size in bytes | 8388608 (8MB) |
| backup.max-retries | Maximum retry attempts | 3 |
| backup.thread-pool-size | Number of concurrent threads | 10 |

### Deduplication Configuration

| Property | Description | Default |
|----------|-------------|---------|
| dedup.enabled | Enable deduplication | true |
| dedup.reference-count-file | Reference count storage file | dedup-references.json |

## Testing

Run unit tests:
```bash
mvn test
```

Run integration tests (requires S3 or LocalStack):
```bash
mvn verify
```

## Security Considerations

- **Never commit AWS credentials** to version control
- Use environment variables or secret management systems for credentials
- Enable S3 bucket encryption (SSE-S3, SSE-KMS, or SSE-C)
- Use IAM roles instead of access keys when possible
- Implement bucket policies for least privilege access
- Enable S3 versioning for backup immutability

## Performance Optimization

1. **Concurrent Uploads/Downloads**: Adjust `thread-pool-size` based on network bandwidth
2. **Chunk Size**: Tune `chunk-size` based on average file size and network conditions
3. **Deduplication**: Enable deduplication to reduce storage costs for similar data
4. **Incremental Backups**: Leverage MD5-based incremental backups to minimize transfers
5. **S3 Transfer Acceleration**: Consider for cross-region backups

## Troubleshooting

### Common Issues

1. **Connection Timeout**
   - Check AWS credentials and region
   - Verify network connectivity to S3
   - Check security group rules

2. **MD5 Mismatch**
   - Verify data integrity during transfer
   - Check for network corruption
   - Ensure no data modification during backup

3. **Out of Memory**
   - Reduce `thread-pool-size`
   - Reduce `chunk-size`
   - Increase JVM heap size

## Contributing

Contributions are welcome! Please follow these guidelines:

1. Fork the repository
2. Create a feature branch
3. Write tests for new functionality
4. Ensure all tests pass
5. Submit a pull request

## License

[Specify your license here]

## Support

For issues and questions:
- GitHub Issues: [repository-url]/issues
- Email: support@example.com

## Changelog

### Version 1.0.0
- Initial release
- Full backup and restore functionality
- Data deduplication
- Incremental backups
- MD5 verification
- Archive management
- Concurrent processing