package uz.mentr.api.test.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

/**
 * One entry in the ranking list for a test.
 * Ordered by rank ASC (rank 1 = best score).
 * For individual tests, rank is always 1.
 */
@Data
@Builder
public class TestRankingItemResponse {
    private int rank;
    private String studentId;
    private String studentFirstName;
    private String studentLastName;
    private BigDecimal score;
    private BigDecimal percentValue;
    /** Pre-computed: percentValue if present, else score, else 0. */
    private BigDecimal effectiveScore;
    private String teacherComment;
}
