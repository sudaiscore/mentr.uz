package uz.mentr.api.lesson.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class GenerateLessonsResponse {
    private int generatedCount;
    private int skippedCount;   // slots that already existed
    private String groupName;
    private String fromDate;
    private String toDate;
}
