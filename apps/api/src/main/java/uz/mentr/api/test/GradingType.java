package uz.mentr.api.test;

/**
 * Determines which numeric field is primary for this test.
 * <ul>
 *   <li>SCORE — teacher enters raw score; ranking uses {@code score}.</li>
 *   <li>PERCENT — teacher enters percentage; ranking uses {@code percent_value}.</li>
 * </ul>
 * Stored as PostgreSQL enum grading_type.
 */
public enum GradingType {
    SCORE,
    PERCENT
}
