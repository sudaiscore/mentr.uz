package uz.mentr.api.lesson;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Tenant-safe lesson repository.
 * <strong>Never fetch by id alone — always use findByIdAndTeacherId.</strong>
 */
@Repository
public interface LessonRepository extends JpaRepository<Lesson, UUID> {

    Optional<Lesson> findByIdAndTeacherId(UUID id, UUID teacherId);

    // ─── Paginated search ────────────────────────────────────────────────

    @Query("""
        SELECT l FROM Lesson l
        WHERE l.teacher.id = :teacherId
          AND (:from    IS NULL OR l.lessonDate >= :from)
          AND (:to      IS NULL OR l.lessonDate <= :to)
          AND (:groupId IS NULL OR l.group.id   = :groupId)
        ORDER BY l.startDatetime ASC
        """)
    Page<Lesson> searchLessons(
            @Param("teacherId") UUID teacherId,
            @Param("from")      LocalDate from,
            @Param("to")        LocalDate to,
            @Param("groupId")   UUID groupId,
            Pageable pageable
    );

    @Query("""
        SELECT l FROM Lesson l
        WHERE l.teacher.id = :teacherId
          AND (:from    IS NULL OR l.lessonDate >= :from)
          AND (:to      IS NULL OR l.lessonDate <= :to)
          AND (:groupId IS NULL OR l.group.id   = :groupId)
          AND l.status = :status
        ORDER BY l.startDatetime ASC
        """)
    Page<Lesson> searchLessonsByStatus(
            @Param("teacherId") UUID teacherId,
            @Param("from")      LocalDate from,
            @Param("to")        LocalDate to,
            @Param("groupId")   UUID groupId,
            @Param("status")    LessonStatus status,
            Pageable pageable
    );

    // ─── Calendar (non-paged) ────────────────────────────────────────────

    @Query("""
        SELECT l FROM Lesson l
        WHERE l.teacher.id = :teacherId
          AND l.lessonDate >= :from
          AND l.lessonDate <= :to
          AND (:groupId IS NULL OR l.group.id = :groupId)
        ORDER BY l.startDatetime ASC
        """)
    List<Lesson> findCalendarLessons(
            @Param("teacherId") UUID teacherId,
            @Param("from")      LocalDate from,
            @Param("to")        LocalDate to,
            @Param("groupId")   UUID groupId
    );

    // ─── Duplicate prevention ────────────────────────────────────────────

    /**
     * Check if a lesson already exists for this group and exact start time.
     * Used during generation to skip duplicates.
     */
    boolean existsByGroupIdAndStartDatetime(UUID groupId, Instant startDatetime);

    Optional<Lesson> findFirstByTeacherIdAndGroupIdAndLessonDateOrderByStartDatetimeAsc(
            UUID teacherId,
            UUID groupId,
            LocalDate lessonDate
    );
}
