package uz.mentr.api.parentlink;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import uz.mentr.api.user.profile.StudentProfile;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Repository
public interface StudentParentRepository extends JpaRepository<StudentParent, UUID> {

    boolean existsByParentIdAndStudentId(UUID parentId, UUID studentId);

    @Query("""
        SELECT sp FROM StudentParent sp
        JOIN FETCH sp.student s
        LEFT JOIN FETCH s.user
        WHERE sp.parent.id = :parentId
          AND sp.student.id = :studentId
        """)
    Optional<StudentParent> findByParentIdAndStudentId(
            @Param("parentId") UUID parentId,
            @Param("studentId") UUID studentId
    );

    @Query("""
        SELECT sp FROM StudentParent sp
        JOIN FETCH sp.student s
        LEFT JOIN FETCH s.user
        WHERE sp.parent.id = :parentId
        ORDER BY s.lastName, s.firstName
        """)
    List<StudentParent> findAllByParentId(@Param("parentId") UUID parentId);

    @Query("""
        SELECT s FROM StudentParent sp
        JOIN sp.student s
        LEFT JOIN FETCH s.user
        WHERE sp.parent.id = :parentId
        ORDER BY s.lastName, s.firstName
        """)
    List<StudentProfile> findAllStudentsByParentId(@Param("parentId") UUID parentId);

    @Query("""
        SELECT sp FROM StudentParent sp
        JOIN FETCH sp.parent p
        JOIN FETCH p.user
        JOIN FETCH sp.student s
        LEFT JOIN FETCH s.user
        WHERE s.id IN :studentIds
        """)
    List<StudentParent> findAllByStudentIdInWithParentAndStudent(@Param("studentIds") Set<UUID> studentIds);
}
