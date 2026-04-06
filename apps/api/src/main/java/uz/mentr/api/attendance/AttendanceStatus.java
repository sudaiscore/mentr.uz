package uz.mentr.api.attendance;

/** Student attendance status for one lesson occurrence. Stored as PostgreSQL enum attendance_status. */
public enum AttendanceStatus {
    PRESENT,
    ABSENT,
    LATE,
    EXCUSED
}
