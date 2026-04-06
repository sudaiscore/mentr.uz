package uz.mentr.api.group;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface GroupScheduleRepository extends JpaRepository<GroupSchedule, UUID> {

    /** All schedules for a group (tenant-safe via teacherId). */
    List<GroupSchedule> findAllByGroupIdAndTeacherId(UUID groupId, UUID teacherId);

    /** Delete all schedules for a group — used during schedule replacement in PATCH. */
    @Modifying
    @Query("DELETE FROM GroupSchedule gs WHERE gs.group.id = :groupId AND gs.teacher.id = :teacherId")
    int deleteAllByGroupIdAndTeacherId(
            @Param("groupId")    UUID groupId,
            @Param("teacherId")  UUID teacherId
    );
}
