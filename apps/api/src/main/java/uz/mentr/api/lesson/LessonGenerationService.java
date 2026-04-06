package uz.mentr.api.lesson;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.mentr.api.common.exception.ApiException;
import uz.mentr.api.group.Group;
import uz.mentr.api.group.GroupRepository;
import uz.mentr.api.group.GroupSchedule;
import uz.mentr.api.group.GroupScheduleRepository;
import uz.mentr.api.user.profile.TeacherProfile;

import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Stateless service responsible for generating {@link Lesson} rows
 * from a group's active {@link GroupSchedule} entries.
 *
 * <h3>Algorithm</h3>
 * <ol>
 *   <li>Load all active schedules for the group (tenant-scoped).</li>
 *   <li>Build a weekday → schedules map.</li>
 *   <li>Iterate every date in [fromDate, toDate].</li>
 *   <li>For each matching schedule slot:
 *     <ol>
 *       <li>Combine {@code date + startTime + zone} → {@code startDatetime} (Instant).</li>
 *       <li>Call {@link LessonRepository#existsByGroupIdAndStartDatetime} for O(1) dup check.</li>
 *       <li>If not duplicate → build {@link Lesson} and accumulate.</li>
 *     </ol>
 *   </li>
 *   <li>Batch-save all new lessons.</li>
 * </ol>
 *
 * <h3>Timezone</h3>
 * <p>Uses {@code Asia/Tashkent} (UTC+5) as the default zone. Add a
 * {@code timezone} field to {@code teacher_profiles} in a future migration
 * to make this per-teacher configurable.</p>
 *
 * <h3>Duplicate prevention</h3>
 * <p>Service-layer: {@code existsByGroupIdAndStartDatetime} before inserting.<br>
 * DB-layer: partial unique index {@code uq_lessons_group_start} as safety net.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LessonGenerationService {

    static final int MAX_RANGE_DAYS = 366;

    // TODO: replace with per-teacher timezone from teacher_profiles
    static final ZoneId DEFAULT_ZONE = ZoneId.of("Asia/Tashkent");

    private final GroupRepository groupRepository;
    private final GroupScheduleRepository scheduleRepository;
    private final LessonRepository lessonRepository;

    /**
     * Generate lessons for one group over a date range.
     *
     * @return count of lessons generated (skipped duplicates not counted)
     */
    @Transactional
    public GenerationResult generate(TeacherProfile teacher, UUID groupId,
                                     LocalDate fromDate, LocalDate toDate) {
        // ── Validate range ────────────────────────────────────────────────
        if (fromDate.isAfter(toDate)) {
            throw ApiException.badRequest("fromDate must not be after toDate");
        }
        long days = fromDate.until(toDate, java.time.temporal.ChronoUnit.DAYS);
        if (days > MAX_RANGE_DAYS) {
            throw ApiException.badRequest("Date range must not exceed " + MAX_RANGE_DAYS + " days");
        }

        // ── Resolve group (tenant-safe) ───────────────────────────────────
        Group group = groupRepository.findByIdAndTeacherId(groupId, teacher.getId())
                .orElseThrow(() -> ApiException.notFound("Group not found"));

        // ── Load active schedules ─────────────────────────────────────────
        List<GroupSchedule> schedules = scheduleRepository
                .findAllByGroupIdAndTeacherId(groupId, teacher.getId())
                .stream()
                .filter(GroupSchedule::isActive)
                .toList();

        if (schedules.isEmpty()) {
            log.warn("No active schedules for group {} — nothing to generate", groupId);
            return new GenerationResult(0, 0, group.getName());
        }

        // ── Build weekday → schedule slot map (ISO: 1=Mon, 7=Sun) ────────
        Map<Integer, List<GroupSchedule>> byWeekday = schedules.stream()
                .collect(Collectors.groupingBy(GroupSchedule::getWeekday));

        // ── Iterate dates, build lesson records ───────────────────────────
        List<Lesson> toSave = new ArrayList<>();
        int skipped = 0;

        LocalDate cursor = fromDate;
        while (!cursor.isAfter(toDate)) {
            int isoDay = cursor.getDayOfWeek().getValue();  // 1=Mon .. 7=Sun

            List<GroupSchedule> slotsForDay = byWeekday.getOrDefault(isoDay, List.of());
            for (GroupSchedule slot : slotsForDay) {
                Instant startInstant = toInstant(cursor, slot.getStartTime());
                Instant endInstant   = toInstant(cursor, slot.getEndTime());

                // O(1) duplicate check — skips if same group + start_datetime exists
                if (lessonRepository.existsByGroupIdAndStartDatetime(group.getId(), startInstant)) {
                    skipped++;
                    continue;
                }

                Lesson lesson = new Lesson();
                lesson.setTeacher(teacher);
                lesson.setGroup(group);
                lesson.setLessonDate(cursor);
                lesson.setStartDatetime(startInstant);
                lesson.setEndDatetime(endInstant);
                lesson.setStatus(LessonStatus.SCHEDULED);
                lesson.setCreatedFromSchedule(slot);
                toSave.add(lesson);
            }
            cursor = cursor.plusDays(1);
        }

        lessonRepository.saveAll(toSave);
        log.info("Generated {} lessons for group {} ({} skipped duplicates)",
                toSave.size(), groupId, skipped);

        return new GenerationResult(toSave.size(), skipped, group.getName());
    }

    // ─── Helpers ──────────────────────────────────────────────────────────

    private Instant toInstant(LocalDate date, LocalTime time) {
        return LocalDateTime.of(date, time)
                .atZone(DEFAULT_ZONE)
                .toInstant();
    }

    // ─── Result record ────────────────────────────────────────────────────

    public record GenerationResult(int generated, int skipped, String groupName) {}
}
