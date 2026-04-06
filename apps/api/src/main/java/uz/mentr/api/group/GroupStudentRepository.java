package uz.mentr.api.group;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface GroupStudentRepository extends JpaRepository<GroupStudent, UUID> {

    List<GroupStudent> findByGroup_IdAndTeacher_IdAndStatusAndLeftAtIsNullOrderByJoinedAt(
            UUID groupId,
            UUID teacherId,
            GroupStudentStatus status
    );

    default List<GroupStudent> findActiveMembersByGroupId(UUID groupId, UUID teacherId) {
        return findByGroup_IdAndTeacher_IdAndStatusAndLeftAtIsNullOrderByJoinedAt(
                groupId,
                teacherId,
                GroupStudentStatus.ACTIVE
        );
    }

    Optional<GroupStudent> findFirstByStudent_IdAndTeacher_IdAndStatusAndLeftAtIsNull(
            UUID studentId,
            UUID teacherId,
            GroupStudentStatus status
    );

    default Optional<GroupStudent> findActiveByStudentId(UUID studentId, UUID teacherId) {
        return findFirstByStudent_IdAndTeacher_IdAndStatusAndLeftAtIsNull(
                studentId,
                teacherId,
                GroupStudentStatus.ACTIVE
        );
    }

    Optional<GroupStudent> findByGroup_IdAndStudent_IdAndTeacher_Id(
            UUID groupId,
            UUID studentId,
            UUID teacherId
    );

    default Optional<GroupStudent> findByGroupAndStudentAndTeacher(UUID groupId, UUID studentId, UUID teacherId) {
        return findByGroup_IdAndStudent_IdAndTeacher_Id(groupId, studentId, teacherId);
    }

    default List<GroupStudent> findAllActiveByGroupIdAndTeacherId(UUID groupId, UUID teacherId) {
        return findActiveMembersByGroupId(groupId, teacherId);
    }

    List<GroupStudent> findByTeacher_IdAndStatusAndLeftAtIsNullOrderByJoinedAt(
            UUID teacherId,
            GroupStudentStatus status
    );

    default List<GroupStudent> findAllActiveMembershipsByTeacherId(UUID teacherId) {
        return findByTeacher_IdAndStatusAndLeftAtIsNullOrderByJoinedAt(
                teacherId,
                GroupStudentStatus.ACTIVE
        );
    }
}
