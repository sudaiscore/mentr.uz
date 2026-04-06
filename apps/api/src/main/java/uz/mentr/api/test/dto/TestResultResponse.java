package uz.mentr.api.test.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
public class TestResultResponse {
    private String id;
    private String studentId;
    private String studentFirstName;
    private String studentLastName;
    private BigDecimal score;
    private BigDecimal percentValue;
    /** DENSE rank within the group. Null for individual tests. */
    private Integer rankInGroup;
    private String teacherComment;
    private Instant createdAt;
    private Instant updatedAt;
}
