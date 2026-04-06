package uz.mentr.api.homework;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface HomeworkSubmissionRepository extends JpaRepository<HomeworkSubmission, UUID> {

    Optional<HomeworkSubmission> findByIdAndTeacherId(UUID id, UUID teacherId);

    Optional<HomeworkSubmission> findByHomeworkIdAndStudentId(UUID homeworkId, UUID studentId);

    List<HomeworkSubmission> findAllByHomeworkIdAndTeacherId(UUID homeworkId, UUID teacherId);

    /**
     * Count submissions by status for a homework (used in list/detail summaries).
     */
    @Query("""
        SELECT hs.status, COUNT(hs) FROM HomeworkSubmission hs
        WHERE hs.homework.id = :homeworkId
        GROUP BY hs.status
        """)
    List<Object[]> countByStatusForHomework(@Param("homeworkId") UUID homeworkId);
}
