package uz.mentr.api.lesson;

import uz.mentr.api.lesson.dto.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface LessonService {
    LessonPageResponse list(UUID userId, LocalDate from, LocalDate to,
                            UUID groupId, LessonStatus status, int page, int size);
    List<LessonCalendarItemResponse> calendar(UUID userId, LocalDate from, LocalDate to, UUID groupId);
    LessonDetailResponse get(UUID userId, UUID lessonId);
    GenerateLessonsResponse generate(UUID userId, GenerateLessonsRequest request);
    LessonDetailResponse reschedule(UUID userId, UUID lessonId, RescheduleLessonRequest request);
    LessonDetailResponse cancel(UUID userId, UUID lessonId, CancelLessonRequest request);
}
