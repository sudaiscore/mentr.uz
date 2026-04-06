package uz.mentr.api.attendance;

import uz.mentr.api.attendance.dto.*;
import uz.mentr.api.auth.AuthenticatedPrincipal;

import java.util.List;
import java.util.UUID;

public interface AttendanceService {
    List<AttendanceItemResponse> bulkMark(UUID userId, UUID lessonId, MarkAttendanceBulkRequest request);
    AttendanceItemResponse updateSingle(UUID userId, UUID attendanceId, UpdateAttendanceRequest request);
    LessonAttendanceResponse getLessonAttendance(UUID userId, UUID lessonId);
    List<StudentAttendanceHistoryItem> getStudentHistory(AuthenticatedPrincipal principal, UUID studentId);
    GroupAttendanceSummaryResponse getGroupSummary(UUID userId, UUID groupId);
}
