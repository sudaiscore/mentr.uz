package uz.mentr.api.homework.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;

/** Compact homework row for paginated list. */
@Data
@Builder
public class HomeworkListItemResponse {
    private String id;
    private String title;
    /** Null for student-assigned homework. */
    private String groupId;
    private String groupName;
    /** Null for group-assigned homework. */
    private String studentId;
    private String studentFullName;
    private String lessonId;
    private LocalDate assignedDate;
    private int submissionCount;
    private Instant createdAt;
}
