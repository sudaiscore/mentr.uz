package uz.mentr.api.homework;

import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.homework.dto.*;

import java.util.UUID;

public interface HomeworkService {
    HomeworkPageResponse list(AuthenticatedPrincipal principal, UUID groupId, UUID studentId, int page, int size);
    HomeworkDetailResponse create(UUID userId, CreateHomeworkRequest request);
    HomeworkDetailResponse get(AuthenticatedPrincipal principal, UUID homeworkId);
    HomeworkDetailResponse update(UUID userId, UUID homeworkId, UpdateHomeworkRequest request);
    void delete(UUID userId, UUID homeworkId);
    HomeworkSubmissionResponse review(UUID userId, UUID submissionId, ReviewHomeworkSubmissionRequest request);
    HomeworkSubmissionResponse submit(UUID studentUserId, UUID homeworkId, HomeworkSubmissionRequest request);
}
