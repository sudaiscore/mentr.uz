package uz.mentr.api.group;

/** Student membership lifecycle within a group. Stored as PostgreSQL enum group_student_status. */
public enum GroupStudentStatus {
    ACTIVE,
    LEFT,
    ARCHIVED
}
