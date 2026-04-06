package uz.mentr.api.upload;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UploadedFileRepository extends JpaRepository<UploadedFile, UUID> {

    long countByIdIn(Collection<UUID> ids);

    long countByIdInAndUploadedByUserIdAndOwnerType(
            Collection<UUID> ids,
            UUID uploadedByUserId,
            UploadedFileOwnerType ownerType
    );

    Optional<UploadedFile> findByIdAndUploadedByUserId(UUID id, UUID uploadedByUserId);

    Optional<UploadedFile> findByBucketNameAndStoredPath(String bucketName, String storedPath);
}
