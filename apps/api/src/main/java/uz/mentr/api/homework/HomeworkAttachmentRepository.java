package uz.mentr.api.homework;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface HomeworkAttachmentRepository extends JpaRepository<HomeworkAttachment, UUID> {

    List<HomeworkAttachment> findAllByHomeworkId(UUID homeworkId);

    long countByFileId(UUID fileId);

    /** Delete all attachments for a homework — used on full attachment replacement in PATCH. */
    @Modifying
    @Query("DELETE FROM HomeworkAttachment ha WHERE ha.homework.id = :homeworkId")
    int deleteAllByHomeworkId(@Param("homeworkId") UUID homeworkId);
}
