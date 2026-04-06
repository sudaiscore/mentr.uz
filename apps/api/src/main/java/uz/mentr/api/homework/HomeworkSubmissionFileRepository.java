package uz.mentr.api.homework;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface HomeworkSubmissionFileRepository extends JpaRepository<HomeworkSubmissionFile, UUID> {

    List<HomeworkSubmissionFile> findAllBySubmissionId(UUID submissionId);

    long countByFileId(UUID fileId);

    /**
     * Delete all files for a submission — called before inserting new files on re-submission.
     * Cascade via JPA orphanRemoval on HomeworkSubmission also handles this,
     * but an explicit @Modifying query is faster than loading the collection.
     */
    @Modifying
    @Query("DELETE FROM HomeworkSubmissionFile sf WHERE sf.submission.id = :submissionId")
    int deleteAllBySubmissionId(@Param("submissionId") UUID submissionId);
}
