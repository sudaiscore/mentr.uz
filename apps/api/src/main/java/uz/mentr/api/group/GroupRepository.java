package uz.mentr.api.group;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Tenant-safe group repository.
 * Always scope queries by teacherId — never fetch by id alone.
 */
@Repository
public interface GroupRepository extends JpaRepository<Group, UUID> {

    Optional<Group> findByIdAndTeacherId(UUID id, UUID teacherId);

    Page<Group> findByTeacherIdOrderByNameAsc(
            UUID teacherId,
            Pageable pageable
    );

    Page<Group> findByTeacherIdAndStatusOrderByNameAsc(
            UUID teacherId,
            GroupStatus status,
            Pageable pageable
    );

    @Query("""
        SELECT g FROM Group g
        WHERE g.teacher.id = :teacherId
          AND LOWER(g.name) LIKE LOWER(CONCAT('%', :search, '%'))
        ORDER BY g.name
        """)
    Page<Group> searchByTeacherAndSearch(
            @Param("teacherId") UUID teacherId,
            @Param("search") String search,
            Pageable pageable
    );

    @Query("""
        SELECT g FROM Group g
        WHERE g.teacher.id = :teacherId
          AND g.status = :status
          AND LOWER(g.name) LIKE LOWER(CONCAT('%', :search, '%'))
        ORDER BY g.name
        """)
    Page<Group> searchByTeacherAndStatusAndSearch(
            @Param("teacherId") UUID teacherId,
            @Param("status") GroupStatus status,
            @Param("search") String search,
            Pageable pageable
    );

    long countByTeacherIdAndStatus(UUID teacherId, GroupStatus status);

    long countByTeacherId(UUID teacherId);

    Optional<Group> findByTeacherIdAndName(UUID teacherId, String name);
}
