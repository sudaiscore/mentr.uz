package uz.mentr.api.messaging;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import uz.mentr.api.parentlink.StudentParent;
import uz.mentr.api.user.profile.ParentProfile;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface MessagingAudienceRepository extends Repository<StudentParent, UUID> {

    @Query("""
        SELECT DISTINCT p FROM StudentParent sp
        JOIN sp.parent p
        JOIN FETCH p.user
        JOIN sp.student s
        WHERE s.teacher.id = :teacherId
          AND p.id = :parentId
        """)
    Optional<ParentProfile> findLinkedParentByTeacherIdAndParentId(
            @Param("teacherId") UUID teacherId,
            @Param("parentId") UUID parentId
    );

    @Query("""
        SELECT DISTINCT p FROM StudentParent sp
        JOIN sp.parent p
        JOIN FETCH p.user
        JOIN sp.student s
        WHERE s.teacher.id = :teacherId
        ORDER BY p.fullName
        """)
    List<ParentProfile> findDistinctParentsByTeacherId(@Param("teacherId") UUID teacherId);

    @Query("""
        SELECT DISTINCT p FROM StudentParent sp
        JOIN sp.parent p
        JOIN FETCH p.user
        WHERE sp.student.id IN :studentIds
        ORDER BY p.fullName
        """)
    List<ParentProfile> findDistinctParentsByStudentIds(@Param("studentIds") Set<UUID> studentIds);
}
