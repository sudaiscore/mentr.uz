package uz.mentr.api.dev;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import uz.mentr.api.attendance.AttendanceRecord;
import uz.mentr.api.attendance.AttendanceRepository;
import uz.mentr.api.attendance.AttendanceStatus;
import uz.mentr.api.group.*;
import uz.mentr.api.homework.Homework;
import uz.mentr.api.homework.HomeworkRepository;
import uz.mentr.api.lesson.Lesson;
import uz.mentr.api.lesson.LessonRepository;
import uz.mentr.api.lesson.LessonStatus;
import uz.mentr.api.parentlink.StudentParent;
import uz.mentr.api.parentlink.StudentParentRepository;
import uz.mentr.api.student.StudentRepository;
import uz.mentr.api.student.StudentStatus;
import uz.mentr.api.test.GradingType;
import uz.mentr.api.test.Test;
import uz.mentr.api.test.TestMode;
import uz.mentr.api.test.TestRepository;
import uz.mentr.api.test.TestResult;
import uz.mentr.api.test.TestResultRepository;
import uz.mentr.api.user.User;
import uz.mentr.api.user.UserRepository;
import uz.mentr.api.user.UserRole;
import uz.mentr.api.user.profile.ParentProfile;
import uz.mentr.api.user.profile.ParentProfileRepository;
import uz.mentr.api.user.profile.StudentProfile;
import uz.mentr.api.user.profile.TeacherProfile;
import uz.mentr.api.user.profile.TeacherProfileRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * Development-only seed data for local login/testing flows.
 *
 * <p>Creates stable teacher/parent/student credentials and makes sure
 * parent/student apps have one linked student plus minimal visible activity.
 *
 * <p><strong>Never enable in production.</strong>
 */
@Slf4j
@Component
@Profile("dev")
@RequiredArgsConstructor
@Transactional
public class DevDataSeeder implements CommandLineRunner {

    private static final ZoneId DEV_ZONE = ZoneId.of("Asia/Tashkent");

    private static final String SUPER_ADMIN_PHONE    = "+998901234560";
    private static final String SUPER_ADMIN_PASSWORD = "changeme1";

    private static final String TEACHER_PHONE    = "+998901234567";
    private static final String TEACHER_PASSWORD = "changeme1";
    private static final String TEACHER_NAME     = "Dev Teacher";

    private static final String PARENT_PHONE     = "+998901234568";
    private static final String PARENT_PASSWORD  = "changeme1";
    private static final String PARENT_NAME      = "Dev Parent";

    private static final String STUDENT_PHONE     = "+998901234569";
    private static final String STUDENT_PASSWORD  = "changeme1";
    private static final String STUDENT_FIRST_NAME = "Dev";
    private static final String STUDENT_LAST_NAME  = "Student";

    private static final String DEV_GROUP_NAME      = "Dev Parent Student Group";
    private static final String DEV_HOMEWORK_TITLE  = "Dev Homework: Intro Practice";
    private static final String DEV_TEST_TITLE      = "Dev Test: Placement Quiz";
    private static final String DEV_ACTIVITY_NOTE   = "Seeded for local parent/student testing";

    private final UserRepository userRepository;
    private final TeacherProfileRepository teacherProfileRepository;
    private final ParentProfileRepository parentProfileRepository;
    private final StudentRepository studentRepository;
    private final StudentParentRepository studentParentRepository;
    private final GroupRepository groupRepository;
    private final GroupScheduleRepository groupScheduleRepository;
    private final GroupStudentRepository groupStudentRepository;
    private final LessonRepository lessonRepository;
    private final AttendanceRepository attendanceRepository;
    private final HomeworkRepository homeworkRepository;
    private final TestRepository testRepository;
    private final TestResultRepository testResultRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        log.warn("============================================================");
        log.warn("  DEV PROFILE ACTIVE — seeding local login/testing data");
        log.warn("============================================================");

        try {
            SeedSummary summary = seedDevData();

            log.warn("  SuperAdmin: phone={} password={} ({})", SUPER_ADMIN_PHONE, SUPER_ADMIN_PASSWORD, summary.superAdminStatus());
            log.warn("  Teacher: phone={} password={}", TEACHER_PHONE, TEACHER_PASSWORD);
            log.warn("  Parent : phone={} password={} ({})", PARENT_PHONE, PARENT_PASSWORD, summary.parentStatus());
            log.warn("  Student: phone={} password={} ({})", STUDENT_PHONE, STUDENT_PASSWORD, summary.studentUserStatus());
            log.warn("  Linked student profile: {} [{}] ({})",
                    summary.studentFullName(), summary.studentProfileId(), summary.studentProfileStatus());
            log.warn("  Parent-child link: {}", summary.parentLinkCreated() ? "created" : "already existed");
            log.warn("  Activity data: group='{}', homework='{}', test='{}'",
                    summary.groupName(), summary.homeworkStatus(), summary.testStatus());
            log.warn("  ⚠ DEV-ONLY credentials. Do not use in production.");
        } catch (Exception e) {
            log.error("Dev seeder failed: {}", e.getMessage(), e);
        }

        log.warn("============================================================");
    }

    private SeedSummary seedDevData() {
        EnsuredUser superAdminUserState = ensureUser(SUPER_ADMIN_PHONE, SUPER_ADMIN_PASSWORD, UserRole.SUPER_ADMIN);
        EnsuredUser teacherUserState = ensureUser(TEACHER_PHONE, TEACHER_PASSWORD, UserRole.TEACHER);
        EnsuredTeacher teacherState = ensureTeacherProfile(teacherUserState.user());

        EnsuredUser parentUserState = ensureUser(PARENT_PHONE, PARENT_PASSWORD, UserRole.PARENT);
        EnsuredParent parentState = ensureParentProfile(parentUserState.user());

        EnsuredUser studentUserState = ensureUser(STUDENT_PHONE, STUDENT_PASSWORD, UserRole.STUDENT);
        EnsuredStudent studentState = ensureStudentProfile(teacherState.profile(), studentUserState.user());

        boolean parentLinkCreated = ensureParentLink(parentState.profile(), studentState.profile());
        EnsuredGroup groupState = ensureGroup(studentState.profile(), teacherState.profile());
        String homeworkStatus = ensureHomework(teacherState.profile(), teacherUserState.user().getId(), groupState.group());
        String testStatus = ensureTest(teacherState.profile(), teacherUserState.user().getId(), groupState.group(), studentState.profile());

        if (groupState.membershipActive()) {
            ensureAttendance(teacherState.profile(), groupState.group(), studentState.profile());
        }

        return new SeedSummary(
                superAdminUserState.created() ? "created" : "already existed",
                parentUserState.created() || parentState.created() ? "created or repaired" : "already existed",
                studentUserState.created() ? "created" : "already existed",
                studentState.profile().getFullName(),
                studentState.profile().getId().toString(),
                studentState.statusLabel(),
                parentLinkCreated,
                groupState.group().getName(),
                homeworkStatus,
                testStatus
        );
    }

    private EnsuredUser ensureUser(String phone, String rawPassword, UserRole role) {
        Optional<User> existingOpt = userRepository.findByPhone(phone);
        if (existingOpt.isPresent()) {
            User existing = existingOpt.get();
            if (existing.getRole() != role) {
                throw new IllegalStateException(
                        "Phone " + phone + " already belongs to role " + existing.getRole()
                                + ", expected " + role + " for dev seed");
            }
            existing.setPasswordHash(passwordEncoder.encode(rawPassword));
            existing.setActive(true);
            return new EnsuredUser(userRepository.save(existing), false);
        }

        User created = new User();
        created.setPhone(phone);
        created.setPasswordHash(passwordEncoder.encode(rawPassword));
        created.setRole(role);
        created.setActive(true);
        return new EnsuredUser(userRepository.save(created), true);
    }

    private EnsuredTeacher ensureTeacherProfile(User teacherUser) {
        return teacherProfileRepository.findByUserId(teacherUser.getId())
                .map(existing -> {
                    if (existing.getFullName() == null || existing.getFullName().isBlank()) {
                        existing.setFullName(TEACHER_NAME);
                        existing = teacherProfileRepository.save(existing);
                    }
                    return new EnsuredTeacher(existing, false);
                })
                .orElseGet(() -> {
                    TeacherProfile profile = new TeacherProfile();
                    profile.setUser(teacherUser);
                    profile.setFullName(TEACHER_NAME);
                    return new EnsuredTeacher(teacherProfileRepository.save(profile), true);
                });
    }

    private EnsuredParent ensureParentProfile(User parentUser) {
        return parentProfileRepository.findByUserId(parentUser.getId())
                .map(existing -> {
                    if (existing.getFullName() == null || existing.getFullName().isBlank()) {
                        existing.setFullName(PARENT_NAME);
                        existing = parentProfileRepository.save(existing);
                    }
                    return new EnsuredParent(existing, false);
                })
                .orElseGet(() -> {
                    ParentProfile profile = new ParentProfile();
                    profile.setUser(parentUser);
                    profile.setFullName(PARENT_NAME);
                    return new EnsuredParent(parentProfileRepository.save(profile), true);
                });
    }

    private EnsuredStudent ensureStudentProfile(TeacherProfile teacher, User studentUser) {
        Optional<StudentProfile> linkedProfile = studentRepository.findByUserId(studentUser.getId());
        if (linkedProfile.isPresent()) {
            StudentProfile existing = linkedProfile.get();
            if (!existing.getTeacher().getId().equals(teacher.getId())) {
                throw new IllegalStateException("Dev student user is already linked to another teacher tenant");
            }
            activateStudent(existing);
            return new EnsuredStudent(studentRepository.save(existing), "already linked profile");
        }

        Optional<StudentProfile> samePhone = studentRepository
                .findFirstByTeacherIdAndPhone(teacher.getId(), STUDENT_PHONE)
                .filter(student -> student.getUser() == null || studentUser.getId().equals(student.getUser().getId()));
        if (samePhone.isPresent()) {
            return new EnsuredStudent(linkStudentProfile(samePhone.get(), studentUser), "reused teacher student by phone");
        }

        Optional<StudentProfile> reusable = studentRepository
                .findFirstByTeacherIdAndUserIsNullOrderByCreatedAtAsc(teacher.getId());
        if (reusable.isPresent()) {
            return new EnsuredStudent(linkStudentProfile(reusable.get(), studentUser), "reused existing unlinked teacher student");
        }

        StudentProfile student = new StudentProfile();
        student.setTeacher(teacher);
        student.setUser(studentUser);
        student.setFirstName(STUDENT_FIRST_NAME);
        student.setLastName(STUDENT_LAST_NAME);
        student.setPhone(STUDENT_PHONE);
        student.setStatus(StudentStatus.ACTIVE);
        student.setNotes(DEV_ACTIVITY_NOTE);
        return new EnsuredStudent(studentRepository.save(student), "created new teacher student profile");
    }

    private StudentProfile linkStudentProfile(StudentProfile student, User studentUser) {
        if (student.getUser() != null && !studentUser.getId().equals(student.getUser().getId())) {
            throw new IllegalStateException(
                    "Student profile " + student.getId() + " is already linked to another user");
        }
        student.setUser(studentUser);
        activateStudent(student);
        if (student.getPhone() == null || student.getPhone().isBlank()) {
            student.setPhone(STUDENT_PHONE);
        }
        return studentRepository.save(student);
    }

    private void activateStudent(StudentProfile student) {
        if (student.getStatus() != StudentStatus.ACTIVE) {
            student.setStatus(StudentStatus.ACTIVE);
        }
    }

    private boolean ensureParentLink(ParentProfile parent, StudentProfile student) {
        if (studentParentRepository.existsByParentIdAndStudentId(parent.getId(), student.getId())) {
            return false;
        }

        StudentParent link = new StudentParent();
        link.setParent(parent);
        link.setStudent(student);
        studentParentRepository.save(link);
        return true;
    }

    private EnsuredGroup ensureGroup(StudentProfile student, TeacherProfile teacher) {
        Optional<GroupStudent> activeMembership = groupStudentRepository
                .findActiveByStudentId(student.getId(), teacher.getId());
        if (activeMembership.isPresent()) {
            GroupStudent membership = normalizeDevMembership(activeMembership.get());
            return new EnsuredGroup(membership.getGroup(), true);
        }

        Group group = groupRepository.findByTeacherIdAndName(teacher.getId(), DEV_GROUP_NAME)
                .orElseGet(() -> createDevGroup(teacher));

        ensureGroupSchedule(group, teacher);

        GroupStudent membership = groupStudentRepository
                .findByGroupAndStudentAndTeacher(group.getId(), student.getId(), teacher.getId())
                .orElse(null);

        if (membership == null) {
            membership = new GroupStudent();
            membership.setGroup(group);
            membership.setTeacher(teacher);
            membership.setStudent(student);
            membership.setStatus(GroupStudentStatus.ACTIVE);
            membership = groupStudentRepository.save(membership);
        } else if (!membership.isActive()) {
            membership.setStatus(GroupStudentStatus.ACTIVE);
            membership.setLeftAt(null);
            if (membership.getJoinedAt() == null) {
                membership.setJoinedAt(Instant.now());
            }
            membership = groupStudentRepository.save(membership);
        }

        membership = normalizeDevMembership(membership);
        return new EnsuredGroup(group, true);
    }

    private GroupStudent normalizeDevMembership(GroupStudent membership) {
        boolean changed = false;
        if (membership.getCustomMonthlyFee() != null) {
            membership.setCustomMonthlyFee(null);
            changed = true;
        }
        if (membership.getJoinedAt() == null) {
            membership.setJoinedAt(Instant.now());
            changed = true;
        }
        if (changed) {
            membership = groupStudentRepository.save(membership);
        }
        return membership;
    }

    private Group createDevGroup(TeacherProfile teacher) {
        Group group = new Group();
        group.setTeacher(teacher);
        group.setName(DEV_GROUP_NAME);
        group.setMonthlyFee(BigDecimal.valueOf(450_000));
        group.setPaymentDueType(PaymentDueType.END_OF_MONTH);
        group.setLessonDurationMinutes(90);
        group.setStatus(GroupStatus.ACTIVE);
        group.setNotes(DEV_ACTIVITY_NOTE);
        return groupRepository.save(group);
    }

    private void ensureGroupSchedule(Group group, TeacherProfile teacher) {
        if (!groupScheduleRepository.findAllByGroupIdAndTeacherId(group.getId(), teacher.getId()).isEmpty()) {
            return;
        }

        GroupSchedule schedule = new GroupSchedule();
        schedule.setGroup(group);
        schedule.setTeacher(teacher);
        schedule.setWeekday(2);
        schedule.setStartTime(LocalTime.of(10, 0));
        schedule.setEndTime(LocalTime.of(11, 30));
        schedule.setActive(true);
        groupScheduleRepository.save(schedule);
    }

    private void ensureAttendance(TeacherProfile teacher, Group group, StudentProfile student) {
        LocalDate lessonDate = LocalDate.now(DEV_ZONE).minusDays(1);
        Lesson lesson = lessonRepository
                .findFirstByTeacherIdAndGroupIdAndLessonDateOrderByStartDatetimeAsc(
                        teacher.getId(), group.getId(), lessonDate)
                .orElseGet(() -> createDevLesson(teacher, group, lessonDate));

        AttendanceRecord record = attendanceRepository
                .findByLessonIdAndStudentId(lesson.getId(), student.getId())
                .orElse(null);

        if (record == null) {
            record = new AttendanceRecord();
            record.setTeacher(teacher);
            record.setLesson(lesson);
            record.setStudent(student);
        }
        record.setStatus(AttendanceStatus.PRESENT);
        record.setNotes(DEV_ACTIVITY_NOTE);
        if (record.getMarkedAt() == null) {
            record.setMarkedAt(Instant.now());
        }
        attendanceRepository.save(record);
    }

    private Lesson createDevLesson(TeacherProfile teacher, Group group, LocalDate lessonDate) {
        ZonedDateTime start = ZonedDateTime.of(lessonDate, LocalTime.of(10, 0), DEV_ZONE);

        Lesson lesson = new Lesson();
        lesson.setTeacher(teacher);
        lesson.setGroup(group);
        lesson.setLessonDate(lessonDate);
        lesson.setStartDatetime(start.toInstant());
        lesson.setEndDatetime(start.plusMinutes(Math.max(group.getLessonDurationMinutes(), 60)).toInstant());
        lesson.setStatus(LessonStatus.COMPLETED);
        lesson.setNotes(DEV_ACTIVITY_NOTE);
        return lessonRepository.save(lesson);
    }

    private String ensureHomework(TeacherProfile teacher, UUID teacherUserId, Group group) {
        Homework existing = homeworkRepository
                .findFirstByTeacherIdAndGroupIdAndTitleOrderByAssignedDateDescCreatedAtDesc(
                        teacher.getId(), group.getId(), DEV_HOMEWORK_TITLE)
                .orElse(null);
        if (existing != null) {
            return "already existed";
        }

        Homework homework = new Homework();
        homework.setTeacher(teacher);
        homework.setGroup(group);
        homework.setTitle(DEV_HOMEWORK_TITLE);
        homework.setDescription("Complete the short intro practice set.");
        homework.setAssignedDate(LocalDate.now(DEV_ZONE).minusDays(1));
        homework.setCreatedByUserId(teacherUserId);
        homeworkRepository.save(homework);
        return "created";
    }

    private String ensureTest(TeacherProfile teacher, UUID teacherUserId, Group group, StudentProfile student) {
        Test test = testRepository
                .findFirstByTeacherIdAndGroupIdAndTitleOrderByTestDateDescCreatedAtDesc(
                        teacher.getId(), group.getId(), DEV_TEST_TITLE)
                .orElse(null);

        String testStatus = "already existed";
        if (test == null) {
            test = new Test();
            test.setTeacher(teacher);
            test.setGroup(group);
            test.setTitle(DEV_TEST_TITLE);
            test.setTestDate(LocalDate.now(DEV_ZONE).minusDays(1));
            test.setMode(TestMode.OFFLINE);
            test.setGradingType(GradingType.SCORE);
            test.setMaxScore(BigDecimal.valueOf(100));
            test.setNotes(DEV_ACTIVITY_NOTE);
            test.setCreatedByUserId(teacherUserId);
            test = testRepository.save(test);
            testStatus = "created";
        }

        TestResult result = testResultRepository
                .findByTestIdAndStudentId(test.getId(), student.getId())
                .orElse(null);
        if (result == null) {
            result = new TestResult();
            result.setTeacher(teacher);
            result.setTest(test);
            result.setStudent(student);
        }
        result.setScore(BigDecimal.valueOf(91));
        result.setPercentValue(null);
        result.setRankInGroup(1);
        result.setTeacherComment("Strong start");
        testResultRepository.save(result);

        return testStatus;
    }

    private record EnsuredUser(User user, boolean created) { }

    private record EnsuredTeacher(TeacherProfile profile, boolean created) { }

    private record EnsuredParent(ParentProfile profile, boolean created) { }

    private record EnsuredStudent(StudentProfile profile, String statusLabel) { }

    private record EnsuredGroup(Group group, boolean membershipActive) { }

    private record SeedSummary(
            String superAdminStatus,
            String parentStatus,
            String studentUserStatus,
            String studentFullName,
            String studentProfileId,
            String studentProfileStatus,
            boolean parentLinkCreated,
            String groupName,
            String homeworkStatus,
            String testStatus
    ) { }
}



