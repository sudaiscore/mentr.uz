package uz.mentr.api.lesson;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.mentr.api.common.exception.ApiException;
import uz.mentr.api.lesson.dto.*;
import uz.mentr.api.notification.NotificationService;
import uz.mentr.api.teacher.TeacherServiceImpl;
import uz.mentr.api.user.profile.TeacherProfile;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Tenant-scoped lesson service.
 * Tenant resolution pattern: userId -> resolveTeacher() -> scoped queries.
 */
@Service
@RequiredArgsConstructor
public class LessonServiceImpl implements LessonService {

    private final LessonRepository lessonRepository;
    private final LessonGenerationService generationService;
    private final TeacherServiceImpl teacherService;
    private final NotificationService notificationService;

    @Override
    @Transactional(readOnly = true)
    public LessonPageResponse list(UUID userId, LocalDate from, LocalDate to,
                                   UUID groupId, LessonStatus status, int page, int size) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);
        size = Math.min(size, 100);

        Page<Lesson> lessonPage = status == null
                ? lessonRepository.searchLessons(teacher.getId(), from, to, groupId, PageRequest.of(page, size))
                : lessonRepository.searchLessonsByStatus(teacher.getId(), from, to, groupId, status, PageRequest.of(page, size));

        return LessonPageResponse.builder()
                .content(lessonPage.getContent().stream().map(this::toListItem).toList())
                .page(page).size(size)
                .totalElements(lessonPage.getTotalElements())
                .totalPages(lessonPage.getTotalPages())
                .last(lessonPage.isLast())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<LessonCalendarItemResponse> calendar(UUID userId, LocalDate from, LocalDate to,
                                                     UUID groupId) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);

        if (from == null || to == null) {
            throw ApiException.badRequest("Both 'from' and 'to' are required for calendar endpoint");
        }
        long days = from.until(to, java.time.temporal.ChronoUnit.DAYS);
        if (days > 92) {
            throw ApiException.badRequest("Calendar range must not exceed 92 days (one quarter)");
        }

        return lessonRepository
                .findCalendarLessons(teacher.getId(), from, to, groupId)
                .stream().map(this::toCalendarItem).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public LessonDetailResponse get(UUID userId, UUID lessonId) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);
        return toDetail(findOwned(lessonId, teacher.getId()));
    }

    @Override
    @Transactional
    public GenerateLessonsResponse generate(UUID userId, GenerateLessonsRequest request) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);

        LessonGenerationService.GenerationResult result = generationService.generate(
                teacher, request.getGroupId(), request.getFromDate(), request.getToDate());

        return GenerateLessonsResponse.builder()
                .generatedCount(result.generated())
                .skippedCount(result.skipped())
                .groupName(result.groupName())
                .fromDate(request.getFromDate().toString())
                .toDate(request.getToDate().toString())
                .build();
    }

    @Override
    @Transactional
    public LessonDetailResponse reschedule(UUID userId, UUID lessonId, RescheduleLessonRequest request) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);
        Lesson lesson = findOwned(lessonId, teacher.getId());

        if (!request.getEndDatetime().isAfter(request.getStartDatetime())) {
            throw ApiException.badRequest("endDatetime must be after startDatetime");
        }
        if (lesson.getStatus() == LessonStatus.CANCELLED) {
            throw ApiException.badRequest("Cannot reschedule a cancelled lesson");
        }

        lesson.setStartDatetime(request.getStartDatetime());
        lesson.setEndDatetime(request.getEndDatetime());
        lesson.setLessonDate(request.getStartDatetime()
                .atZone(LessonGenerationService.DEFAULT_ZONE).toLocalDate());
        lesson.setStatus(LessonStatus.RESCHEDULED);
        if (request.getReason() != null && !request.getReason().isBlank()) {
            lesson.setNotes(request.getReason());
        }

        return toDetail(lessonRepository.save(lesson));
    }

    @Override
    @Transactional
    public LessonDetailResponse cancel(UUID userId, UUID lessonId, CancelLessonRequest request) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);
        Lesson lesson = findOwned(lessonId, teacher.getId());

        if (lesson.getStatus() == LessonStatus.CANCELLED) {
            throw ApiException.badRequest("Lesson is already cancelled");
        }

        lesson.setStatus(LessonStatus.CANCELLED);
        lesson.setHoliday(request.isHoliday());
        lesson.setCancellationReason(request.getReason());
        if (request.getHolidayAnimationKey() != null && !request.getHolidayAnimationKey().isBlank()) {
            lesson.setHolidayAnimationKey(request.getHolidayAnimationKey());
        }

        Lesson saved = lessonRepository.save(lesson);
        notificationService.notifyLessonCancelled(teacher, saved);
        return toDetail(saved);
    }

    private Lesson findOwned(UUID lessonId, UUID teacherId) {
        return lessonRepository.findByIdAndTeacherId(lessonId, teacherId)
                .orElseThrow(() -> ApiException.notFound("Lesson not found"));
    }

    private LessonListItemResponse toListItem(Lesson l) {
        return LessonListItemResponse.builder()
                .id(l.getId().toString())
                .groupId(l.getGroup() != null ? l.getGroup().getId().toString() : null)
                .groupName(l.getGroup() != null ? l.getGroup().getName() : null)
                .lessonDate(l.getLessonDate())
                .startDatetime(l.getStartDatetime())
                .endDatetime(l.getEndDatetime())
                .status(l.getStatus().name())
                .isHoliday(l.isHoliday())
                .build();
    }

    private LessonCalendarItemResponse toCalendarItem(Lesson l) {
        int weekday = l.getLessonDate().getDayOfWeek().getValue();
        return LessonCalendarItemResponse.builder()
                .id(l.getId().toString())
                .groupId(l.getGroup() != null ? l.getGroup().getId().toString() : null)
                .groupName(l.getGroup() != null ? l.getGroup().getName() : null)
                .lessonDate(l.getLessonDate())
                .weekday(weekday)
                .startDatetime(l.getStartDatetime())
                .endDatetime(l.getEndDatetime())
                .status(l.getStatus().name())
                .isHoliday(l.isHoliday())
                .holidayAnimationKey(l.getHolidayAnimationKey())
                .build();
    }

    private LessonDetailResponse toDetail(Lesson l) {
        return LessonDetailResponse.builder()
                .id(l.getId().toString())
                .groupId(l.getGroup() != null ? l.getGroup().getId().toString() : null)
                .groupName(l.getGroup() != null ? l.getGroup().getName() : null)
                .lessonDate(l.getLessonDate())
                .startDatetime(l.getStartDatetime())
                .endDatetime(l.getEndDatetime())
                .status(l.getStatus().name())
                .isHoliday(l.isHoliday())
                .holidayAnimationKey(l.getHolidayAnimationKey())
                .cancellationReason(l.getCancellationReason())
                .notes(l.getNotes())
                .createdFromScheduleId(l.getCreatedFromSchedule() != null
                        ? l.getCreatedFromSchedule().getId().toString() : null)
                .createdAt(l.getCreatedAt())
                .updatedAt(l.getUpdatedAt())
                .build();
    }
}

