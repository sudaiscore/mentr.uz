package uz.mentr.api.upload;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * Metadata row for a browser-uploaded object stored in Supabase Storage.
 * Feature modules reference this entity by UUID through uploaded_files.id.
 */
@Entity
@Table(
    name = "uploaded_files",
    indexes = {
        @Index(name = "idx_uploaded_files_user", columnList = "uploaded_by_user_id"),
        @Index(name = "idx_uploaded_files_teacher", columnList = "teacher_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
public class UploadedFile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "owner_type", length = 64)
    private UploadedFileOwnerType ownerType;

    @Column(name = "bucket_name", length = 255)
    private String bucketName;

    @Column(name = "original_file_name", length = 500)
    private String originalFileName;

    @Column(name = "stored_path", nullable = false, length = 1000)
    private String storedPath;

    @Column(name = "content_type", length = 255)
    private String contentType;

    @Column(name = "size_bytes")
    private Long sizeBytes;

    @Column(name = "teacher_id")
    private UUID teacherId;

    @Column(name = "uploaded_by_user_id", nullable = false)
    private UUID uploadedByUserId;

    @Column(name = "created_at", nullable = false, columnDefinition = "TIMESTAMPTZ")
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false, columnDefinition = "TIMESTAMPTZ")
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
