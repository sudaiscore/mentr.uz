package uz.mentr.api.user.profile;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository for TeacherProfile — primary use: resolve the authenticated
 * teacher's tenant ID from their user ID.
 */
@Repository
public interface TeacherProfileRepository extends JpaRepository<TeacherProfile, UUID> {

    /** Look up a teacher's profile from the authenticated User ID. */
    Optional<TeacherProfile> findByUserId(UUID userId);

    /** Check whether a user already has a teacher profile. */
    boolean existsByUserId(UUID userId);

    Page<TeacherProfile> findAllByOrderByFullNameAsc(Pageable pageable);

    @Query("""
        SELECT t FROM TeacherProfile t
        JOIN t.user u
        WHERE LOWER(t.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
           OR LOWER(COALESCE(t.brandName, '')) LIKE LOWER(CONCAT('%', :search, '%'))
           OR u.phone LIKE CONCAT('%', :search, '%')
        ORDER BY t.fullName ASC
        """)
    Page<TeacherProfile> searchForAdmin(@Param("search") String search, Pageable pageable);

    @Query("""
        SELECT t FROM TeacherProfile t
        JOIN FETCH t.user u
        WHERE t.id = :id
        """)
    Optional<TeacherProfile> findAdminDetailById(@Param("id") UUID id);

    @Query("SELECT COUNT(t) FROM TeacherProfile t WHERE t.user.isActive = true")
    long countActiveTeachers();

    @Query("SELECT COUNT(t) FROM TeacherProfile t WHERE t.user.isActive = false")
    long countSuspendedTeachers();
}
