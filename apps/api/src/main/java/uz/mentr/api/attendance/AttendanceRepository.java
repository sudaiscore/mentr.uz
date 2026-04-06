package uz.mentr.api.attendance;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Repository
public interface AttendanceRepository extends JpaRepository<AttendanceRecord, UUID> {

    Optional<AttendanceRecord> findByIdAndTeacherId(UUID id, UUID teacherId);

    // ─── Lesson-scope ─────────────────────────────────────────────────────

    /** All attendance records for a lesson (tenant-safe). */
    List<AttendanceRecord> findAllByLessonIdAndTeacherId(UUID lessonId, UUID teacherId);

    /**
     * Fetch existing records for a batch of studentIds within one lesson.
     * Used by the upsert logic to load all existing records in a single query.
     */
    @Query("""
        SELECT ar FROM AttendanceRecord ar
        WHERE ar.lesson.id = :lessonId
          AND ar.student.id IN :studentIds
        """)
    List<AttendanceRecord> findAllByLessonIdAndStudentIdIn(
            @Param("lessonId")   UUID lessonId,
            @Param("studentIds") Set<UUID> studentIds
    );

    // ─── Student history ──────────────────────────────────────────────────

    /**
     * Full attendance history for one student, ordered by lesson date descending.
     * Joins lesson and group so the service can build rich history items.
     */
    @Query("""
        SELECT ar FROM AttendanceRecord ar
        JOIN FETCH ar.lesson l
        LEFT JOIN FETCH l.group g
        WHERE ar.student.id = :studentId
          AND ar.teacher.id = :teacherId
        ORDER BY l.lessonDate DESC, l.startDatetime DESC
        """)
    List<AttendanceRecord> findStudentHistory(
            @Param("studentId") UUID studentId,
            @Param("teacherId") UUID teacherId
    );

    // ─── Group aggregate ──────────────────────────────────────────────────

    /**
     * All attendance records for lessons belonging to a group.
     * Used for the group attendance summary endpoint.
     */
    @Query("""
        SELECT ar FROM AttendanceRecord ar
        JOIN ar.lesson l
        WHERE l.group.id = :groupId
          AND ar.teacher.id = :teacherId
        ORDER BY l.startDatetime ASC
        """)
    List<AttendanceRecord> findAllByGroupIdViaLesson(
            @Param("groupId")   UUID groupId,
            @Param("teacherId") UUID teacherId
    );

    Optional<AttendanceRecord> findByLessonIdAndStudentId(UUID lessonId, UUID studentId);
}
