package uz.mentr.api.test.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Compact test row for paginated list. */
@Data
@Builder
public class TestListItemResponse {
    private String id;
    private String title;
    private LocalDate testDate;
    private String mode;
    private String gradingType;
    private BigDecimal maxScore;
    private String groupId;
    private String groupName;
    private String studentId;
    private String studentFullName;
    private int resultCount;
    private Instant createdAt;
}
