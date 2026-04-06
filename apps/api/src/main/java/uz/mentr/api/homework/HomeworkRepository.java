package uz.mentr.api.homework;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface HomeworkRepository extends JpaRepository<Homework, UUID> {

    Optional<Homework> findByIdAndTeacherId(UUID id, UUID teacherId);

    @Query("""
        SELECT h FROM Homework h
        WHERE h.teacher.id = :teacherId
          AND (:groupId   IS NULL OR h.group.id   = :groupId)
          AND (:studentId IS NULL OR h.student.id = :studentId)
        ORDER BY h.assignedDate DESC, h.createdAt DESC
        """)
    Page<Homework> searchByTeacher(
            @Param("teacherId") UUID teacherId,
            @Param("groupId")   UUID groupId,
            @Param("studentId") UUID studentId,
            Pageable pageable
    );

    @Query("""
        SELECT DISTINCT h FROM Homework h
        WHERE h.teacher.id = :teacherId
          AND (
              h.student.id = :studentId
              OR (:activeGroupId IS NOT NULL AND h.group.id = :activeGroupId)
          )
        ORDER BY h.assignedDate DESC, h.createdAt DESC
        """)
    Page<Homework> searchVisibleToStudent(
            @Param("teacherId") UUID teacherId,
            @Param("studentId") UUID studentId,
            @Param("activeGroupId") UUID activeGroupId,
            Pageable pageable
    );

    Optional<Homework> findFirstByTeacherIdAndGroupIdAndTitleOrderByAssignedDateDescCreatedAtDesc(
            UUID teacherId,
            UUID groupId,
            String title
    );
}
