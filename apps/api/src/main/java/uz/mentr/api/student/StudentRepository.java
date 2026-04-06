package uz.mentr.api.student;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import uz.mentr.api.user.profile.StudentProfile;

import java.util.Optional;
import java.util.UUID;

/**
 * Tenant-safe repository for {@link StudentProfile} (student_profiles table).
 * <p>
 * <strong>Never call {@code findById} for a student — always use
 * {@code findByIdAndTeacherId} to enforce tenant isolation.</strong>
 */
@Repository
public interface StudentRepository extends JpaRepository<StudentProfile, UUID> {

    /**
     * Tenant-safe single-student lookup.
     * Returns empty if the student doesn't belong to this teacher.
     */
    Optional<StudentProfile> findByIdAndTeacherId(UUID id, UUID teacherId);

    Page<StudentProfile> findByTeacherIdOrderByLastNameAscFirstNameAsc(
            UUID teacherId,
            Pageable pageable
    );

    /**
     * Paginated, filtered, tenant-scoped student list with status filter.
     */
    Page<StudentProfile> findByTeacherIdAndStatusOrderByLastNameAscFirstNameAsc(
            UUID teacherId,
            StudentStatus status,
            Pageable pageable
    );

    @Query("""
        SELECT s FROM StudentProfile s
        WHERE s.teacher.id = :teacherId
          AND (
            LOWER(s.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(s.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
            OR s.phone LIKE CONCAT('%', :search, '%')
          )
        ORDER BY s.lastName, s.firstName
        """)
    Page<StudentProfile> searchByTeacherAndSearch(
            @Param("teacherId") UUID teacherId,
            @Param("search") String search,
            Pageable pageable
    );

    @Query("""
        SELECT s FROM StudentProfile s
        WHERE s.teacher.id = :teacherId
          AND s.status = :status
          AND (
            LOWER(s.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(s.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
            OR s.phone LIKE CONCAT('%', :search, '%')
          )
        ORDER BY s.lastName, s.firstName
        """)
    Page<StudentProfile> searchByTeacherAndStatusAndSearch(
            @Param("teacherId") UUID teacherId,
            @Param("status") StudentStatus status,
            @Param("search") String search,
            Pageable pageable
    );

    /** Count all students for a teacher (dashboard stat). */
    long countByTeacherId(UUID teacherId);

    /**
     * Resolve a StudentProfile from an authenticated student's User.id.
     * Used by HomeworkService when the caller has role=STUDENT.
     * Custom @Query avoids Spring Data ambiguity on nested 'user.id' path.
     */
    @Query("SELECT s FROM StudentProfile s WHERE s.user.id = :userId")
    Optional<StudentProfile> findByUserId(@Param("userId") UUID userId);

    Optional<StudentProfile> findFirstByTeacherIdAndPhone(UUID teacherId, String phone);

    Optional<StudentProfile> findFirstByTeacherIdAndUserIsNullOrderByCreatedAtAsc(UUID teacherId);
}
