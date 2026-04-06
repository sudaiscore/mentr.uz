package uz.mentr.api.test;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TestRepository extends JpaRepository<Test, UUID> {

    Optional<Test> findByIdAndTeacherId(UUID id, UUID teacherId);

    @Query("""
        SELECT t FROM Test t
        WHERE t.teacher.id = :teacherId
          AND (:groupId   IS NULL OR t.group.id   = :groupId)
          AND (:studentId IS NULL OR t.student.id = :studentId)
        ORDER BY t.testDate DESC, t.createdAt DESC
        """)
    Page<Test> searchByTeacher(
            @Param("teacherId") UUID teacherId,
            @Param("groupId")   UUID groupId,
            @Param("studentId") UUID studentId,
            Pageable pageable
    );

    @Query("""
        SELECT DISTINCT t FROM Test t
        WHERE t.teacher.id = :teacherId
          AND (
              t.student.id = :studentId
              OR (:activeGroupId IS NOT NULL AND t.group.id = :activeGroupId)
          )
        ORDER BY t.testDate DESC, t.createdAt DESC
        """)
    Page<Test> searchVisibleToStudent(
            @Param("teacherId") UUID teacherId,
            @Param("studentId") UUID studentId,
            @Param("activeGroupId") UUID activeGroupId,
            Pageable pageable
    );

    Optional<Test> findFirstByTeacherIdAndGroupIdAndTitleOrderByTestDateDescCreatedAtDesc(
            UUID teacherId,
            UUID groupId,
            String title
    );
}
