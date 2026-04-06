package uz.mentr.api.homework;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.mentr.api.access.AccessScopeService;
import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.common.exception.ApiException;
import uz.mentr.api.group.Group;
import uz.mentr.api.group.GroupRepository;
import uz.mentr.api.group.GroupStudentRepository;
import uz.mentr.api.homework.dto.*;
import uz.mentr.api.lesson.Lesson;
import uz.mentr.api.lesson.LessonRepository;
import uz.mentr.api.notification.NotificationService;
import uz.mentr.api.student.StudentRepository;
import uz.mentr.api.teacher.TeacherServiceImpl;
import uz.mentr.api.upload.UploadedFileOwnerType;
import uz.mentr.api.upload.UploadedFileRepository;
import uz.mentr.api.user.UserRole;
import uz.mentr.api.user.profile.StudentProfile;
import uz.mentr.api.user.profile.TeacherProfile;

import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class HomeworkServiceImpl implements HomeworkService {

    private final HomeworkRepository homeworkRepository;
    private final HomeworkAttachmentRepository attachmentRepository;
    private final HomeworkSubmissionRepository submissionRepository;
    private final HomeworkSubmissionFileRepository submissionFileRepository;
    private final GroupRepository groupRepository;
    private final GroupStudentRepository groupStudentRepository;
    private final StudentRepository studentRepository;
    private final LessonRepository lessonRepository;
    private final UploadedFileRepository uploadedFileRepository;
    private final NotificationService notificationService;
    private final TeacherServiceImpl teacherService;
    private final AccessScopeService accessScopeService;

    @Override
    @Transactional(readOnly = true)
    public HomeworkPageResponse list(AuthenticatedPrincipal principal, UUID groupId, UUID studentId, int page, int size) {
        size = Math.min(size, 100);

        if (principal.role() == UserRole.TEACHER) {
            TeacherProfile teacher = teacherService.resolveTeacher(principal.userId());
            Page<Homework> hwPage = homeworkRepository.searchByTeacher(
                    teacher.getId(), groupId, studentId, PageRequest.of(page, size));

            return HomeworkPageResponse.builder()
                    .content(hwPage.getContent().stream().map(this::toTeacherListItem).toList())
                    .page(page)
                    .size(size)
                    .totalElements(hwPage.getTotalElements())
                    .totalPages(hwPage.getTotalPages())
                    .last(hwPage.isLast())
                    .build();
        }

        if (groupId != null) {
            throw ApiException.badRequest("groupId filter is only available to teachers");
        }

        StudentProfile viewer = resolveViewerStudent(principal, studentId);
        UUID activeGroupId = findActiveGroupId(viewer);

        Page<Homework> hwPage = homeworkRepository.searchVisibleToStudent(
                viewer.getTeacher().getId(),
                viewer.getId(),
                activeGroupId,
                PageRequest.of(page, size)
        );

        return HomeworkPageResponse.builder()
                .content(hwPage.getContent().stream().map(hw -> toVisibleListItem(hw, viewer)).toList())
                .page(page)
                .size(size)
                .totalElements(hwPage.getTotalElements())
                .totalPages(hwPage.getTotalPages())
                .last(hwPage.isLast())
                .build();
    }

    @Override
    @Transactional
    public HomeworkDetailResponse create(UUID userId, CreateHomeworkRequest request) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);
        validateTarget(request.getGroupId(), request.getStudentId());

        Homework hw = new Homework();
        hw.setTeacher(teacher);
        hw.setTitle(request.getTitle().trim());
        hw.setDescription(blankToNull(request.getDescription()));
        hw.setAssignedDate(request.getAssignedDate() != null ? request.getAssignedDate() : LocalDate.now());
        hw.setCreatedByUserId(userId);

        if (request.getGroupId() != null) {
            Group group = groupRepository.findByIdAndTeacherId(request.getGroupId(), teacher.getId())
                    .orElseThrow(() -> ApiException.notFound("Group not found"));
            hw.setGroup(group);
        } else {
            StudentProfile student = studentRepository.findByIdAndTeacherId(request.getStudentId(), teacher.getId())
                    .orElseThrow(() -> ApiException.notFound("Student not found"));
            hw.setStudent(student);
        }

        if (request.getLessonId() != null) {
            hw.setLesson(resolveValidatedLesson(teacher.getId(), request.getLessonId(), hw));
        }

        hw = homeworkRepository.save(hw);

        List<UUID> attachmentFileIds = normalizeFileIds(request.getAttachmentFileIds());
        if (!attachmentFileIds.isEmpty()) {
            validateFileIdsOwnedByUser(attachmentFileIds, userId, UploadedFileOwnerType.HOMEWORK_ATTACHMENT);
            List<HomeworkAttachment> attachments = buildAttachments(hw, attachmentFileIds);
            attachmentRepository.saveAll(attachments);
            hw.setAttachments(attachments);
        }

        notificationService.notifyHomeworkAssigned(teacher, hw);
        return toDetail(hw, List.of());
    }

    @Override
    @Transactional(readOnly = true)
    public HomeworkDetailResponse get(AuthenticatedPrincipal principal, UUID homeworkId) {
        if (principal.role() == UserRole.TEACHER) {
            TeacherProfile teacher = teacherService.resolveTeacher(principal.userId());
            Homework hw = findOwned(homeworkId, teacher.getId());
            List<HomeworkAttachment> attachments = attachmentRepository.findAllByHomeworkId(homeworkId);
            List<HomeworkSubmission> submissions = submissionRepository.findAllByHomeworkIdAndTeacherId(homeworkId, teacher.getId());
            hw.setAttachments(attachments);
            return toDetail(hw, submissions);
        }

        Homework hw = homeworkRepository.findById(homeworkId)
                .orElseThrow(() -> ApiException.notFound("Homework not found"));
        hw.setAttachments(attachmentRepository.findAllByHomeworkId(homeworkId));

        return switch (principal.role()) {
            case STUDENT -> {
                StudentProfile student = accessScopeService.resolveStudentSelf(principal.userId());
                assertHomeworkVisibleToStudent(hw, student);
                List<HomeworkSubmission> visibleSubmissions = findVisibleSubmissions(hw, List.of(student));
                yield toDetail(hw, visibleSubmissions);
            }
            case PARENT -> {
                List<StudentProfile> visibleChildren = accessScopeService.listLinkedChildren(principal.userId()).stream()
                        .filter(child -> isHomeworkVisibleToStudent(hw, child))
                        .toList();
                if (visibleChildren.isEmpty()) {
                    throw ApiException.notFound("Homework not found");
                }
                List<HomeworkSubmission> visibleSubmissions = findVisibleSubmissions(hw, visibleChildren);
                yield toDetail(hw, visibleSubmissions);
            }
            default -> throw ApiException.forbidden("Access denied");
        };
    }

    @Override
    @Transactional
    public HomeworkDetailResponse update(UUID userId, UUID homeworkId, UpdateHomeworkRequest request) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);
        Homework hw = findOwned(homeworkId, teacher.getId());

        if (request.getTitle() != null) hw.setTitle(request.getTitle().trim());
        if (request.getDescription() != null) hw.setDescription(blankToNull(request.getDescription()));

        if (request.getLessonId() != null) {
            hw.setLesson(resolveValidatedLesson(teacher.getId(), request.getLessonId(), hw));
        }

        homeworkRepository.save(hw);

        List<HomeworkAttachment> attachments;
        if (request.getAttachmentFileIds() != null) {
            List<UUID> attachmentFileIds = normalizeFileIds(request.getAttachmentFileIds());
            validateFileIdsOwnedByUser(attachmentFileIds, userId, UploadedFileOwnerType.HOMEWORK_ATTACHMENT);
            attachmentRepository.deleteAllByHomeworkId(homeworkId);
            attachments = buildAttachments(hw, attachmentFileIds);
            attachmentRepository.saveAll(attachments);
        } else {
            attachments = attachmentRepository.findAllByHomeworkId(homeworkId);
        }
        hw.setAttachments(attachments);

        List<HomeworkSubmission> submissions = submissionRepository
                .findAllByHomeworkIdAndTeacherId(homeworkId, teacher.getId());
        return toDetail(hw, submissions);
    }

    @Override
    @Transactional
    public void delete(UUID userId, UUID homeworkId) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);
        Homework hw = findOwned(homeworkId, teacher.getId());
        homeworkRepository.delete(hw);
    }

    @Override
    @Transactional
    public HomeworkSubmissionResponse review(UUID userId, UUID submissionId,
                                             ReviewHomeworkSubmissionRequest request) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);

        if (request.getStatus() == HomeworkStatus.ASSIGNED
                || request.getStatus() == HomeworkStatus.SUBMITTED) {
            throw ApiException.badRequest(
                    "Review status must be REVIEWED or RETURNED, not " + request.getStatus());
        }

        HomeworkSubmission submission = submissionRepository
                .findByIdAndTeacherId(submissionId, teacher.getId())
                .orElseThrow(() -> ApiException.notFound("Submission not found"));

        submission.markReviewed(request.getStatus(), request.getScore(),
                request.getTeacherComment(), userId);
        submissionRepository.save(submission);

        return toSubmissionResponse(submission);
    }

    @Override
    @Transactional
    public HomeworkSubmissionResponse submit(UUID studentUserId, UUID homeworkId,
                                             HomeworkSubmissionRequest request) {
        StudentProfile student = accessScopeService.resolveStudentSelf(studentUserId);

        Homework hw = homeworkRepository.findById(homeworkId)
                .orElseThrow(() -> ApiException.notFound("Homework not found"));

        assertHomeworkVisibleToStudent(hw, student);

        List<UUID> fileIds = normalizeFileIds(request.getFileIds());
        validateFileIdsOwnedByUser(fileIds, studentUserId, UploadedFileOwnerType.HOMEWORK_SUBMISSION);

        HomeworkSubmission submission = submissionRepository
                .findByHomeworkIdAndStudentId(homeworkId, student.getId())
                .orElse(null);

        if (submission == null) {
            submission = new HomeworkSubmission();
            submission.setTeacher(hw.getTeacher());
            submission.setHomework(hw);
            submission.setStudent(student);
            submission.setStatus(HomeworkStatus.SUBMITTED);
        } else {
            submissionFileRepository.deleteAllBySubmissionId(submission.getId());
            submission.markResubmitted();
        }
        submission = submissionRepository.save(submission);

        if (!fileIds.isEmpty()) {
            HomeworkSubmission finalSub = submission;
            List<HomeworkSubmissionFile> files = fileIds.stream().map(fid -> {
                HomeworkSubmissionFile sf = new HomeworkSubmissionFile();
                sf.setSubmission(finalSub);
                sf.setFileId(fid);
                return sf;
            }).toList();
            submissionFileRepository.saveAll(files);
            submission.setSubmissionFiles(files);
        }

        return toSubmissionResponse(submission);
    }

    private Homework findOwned(UUID homeworkId, UUID teacherId) {
        return homeworkRepository.findByIdAndTeacherId(homeworkId, teacherId)
                .orElseThrow(() -> ApiException.notFound("Homework not found"));
    }

    private StudentProfile resolveViewerStudent(AuthenticatedPrincipal principal, UUID requestedStudentId) {
        return switch (principal.role()) {
            case PARENT -> {
                if (requestedStudentId == null) {
                    throw ApiException.badRequest("studentId is required for parent homework queries");
                }
                yield accessScopeService.resolveAccessibleStudent(principal, requestedStudentId);
            }
            case STUDENT -> {
                StudentProfile self = accessScopeService.resolveStudentSelf(principal.userId());
                if (requestedStudentId != null && !self.getId().equals(requestedStudentId)) {
                    throw ApiException.notFound("Student not found");
                }
                yield self;
            }
            default -> throw ApiException.forbidden("Access denied");
        };
    }

    private UUID findActiveGroupId(StudentProfile student) {
        return groupStudentRepository.findActiveByStudentId(student.getId(), student.getTeacher().getId())
                .map(gs -> gs.getGroup().getId())
                .orElse(null);
    }

    private void validateTarget(UUID groupId, UUID studentId) {
        boolean hasGroup = groupId != null;
        boolean hasStudent = studentId != null;
        if (hasGroup == hasStudent) {
            throw ApiException.badRequest(
                    "Exactly one of groupId or studentId must be provided");
        }
    }

    private Lesson resolveValidatedLesson(UUID teacherId, UUID lessonId, Homework hw) {
        Lesson lesson = lessonRepository.findByIdAndTeacherId(lessonId, teacherId)
                .orElseThrow(() -> ApiException.notFound(
                        "Lesson not found or does not belong to this teacher"));

        if (hw.isGroupAssignment()) {
            if (lesson.getGroup() == null || !lesson.getGroup().getId().equals(hw.getGroup().getId())) {
                throw ApiException.badRequest(
                        "Lesson belongs to a different group than this homework assignment. " +
                                "Link a lesson from the same group, or omit lessonId.");
            }
        } else if (hw.isStudentAssignment()) {
            throw ApiException.badRequest("lessonId is only supported for group homework");
        }

        return lesson;
    }

    private void assertHomeworkVisibleToStudent(Homework hw, StudentProfile student) {
        if (!isHomeworkVisibleToStudent(hw, student)) {
            throw ApiException.notFound("Homework not found");
        }
    }

    private boolean isHomeworkVisibleToStudent(Homework hw, StudentProfile student) {
        if (!student.getTeacher().getId().equals(hw.getTeacher().getId())) {
            return false;
        }

        if (hw.getStudent() != null) {
            return hw.getStudent().getId().equals(student.getId());
        }

        if (hw.getGroup() != null) {
            return groupStudentRepository.findActiveByStudentId(student.getId(), student.getTeacher().getId())
                    .map(membership -> membership.getGroup().getId().equals(hw.getGroup().getId()))
                    .orElse(false);
        }

        return false;
    }

    private List<HomeworkSubmission> findVisibleSubmissions(Homework hw, List<StudentProfile> students) {
        if (students.isEmpty()) {
            return List.of();
        }

        List<HomeworkSubmission> all = submissionRepository
                .findAllByHomeworkIdAndTeacherId(hw.getId(), hw.getTeacher().getId());
        Set<UUID> visibleStudentIds = students.stream().map(StudentProfile::getId).collect(java.util.stream.Collectors.toSet());
        return all.stream()
                .filter(submission -> visibleStudentIds.contains(submission.getStudent().getId()))
                .toList();
    }

    private List<UUID> normalizeFileIds(List<UUID> fileIds) {
        if (fileIds == null || fileIds.isEmpty()) {
            return List.of();
        }
        return new ArrayList<>(new LinkedHashSet<>(fileIds));
    }

    private void validateFileIdsOwnedByUser(List<UUID> fileIds, UUID uploadedByUserId, UploadedFileOwnerType ownerType) {
        if (fileIds.isEmpty()) return;
        long found = uploadedFileRepository.countByIdInAndUploadedByUserIdAndOwnerType(fileIds, uploadedByUserId, ownerType);
        if (found != fileIds.size()) {
            throw ApiException.badRequest("One or more file IDs are invalid, belong to another user, or have the wrong ownerType");
        }
    }

    private List<HomeworkAttachment> buildAttachments(Homework hw, List<UUID> fileIds) {
        if (fileIds == null || fileIds.isEmpty()) return List.of();
        return fileIds.stream().map(fid -> {
            HomeworkAttachment ha = new HomeworkAttachment();
            ha.setHomework(hw);
            ha.setFileId(fid);
            return ha;
        }).toList();
    }

    private HomeworkListItemResponse toTeacherListItem(Homework hw) {
        int subCount = submissionRepository.findAllByHomeworkIdAndTeacherId(
                hw.getId(), hw.getTeacher().getId()).size();
        return HomeworkListItemResponse.builder()
                .id(hw.getId().toString())
                .title(hw.getTitle())
                .groupId(hw.getGroup() != null ? hw.getGroup().getId().toString() : null)
                .groupName(hw.getGroup() != null ? hw.getGroup().getName() : null)
                .studentId(hw.getStudent() != null ? hw.getStudent().getId().toString() : null)
                .studentFullName(hw.getStudent() != null ? hw.getStudent().getFullName() : null)
                .lessonId(hw.getLesson() != null ? hw.getLesson().getId().toString() : null)
                .assignedDate(hw.getAssignedDate())
                .submissionCount(subCount)
                .createdAt(hw.getCreatedAt())
                .build();
    }

    private HomeworkListItemResponse toVisibleListItem(Homework hw, StudentProfile viewer) {
        int submissionCount = submissionRepository.findByHomeworkIdAndStudentId(hw.getId(), viewer.getId())
                .map(ignore -> 1)
                .orElse(0);
        return HomeworkListItemResponse.builder()
                .id(hw.getId().toString())
                .title(hw.getTitle())
                .groupId(hw.getGroup() != null ? hw.getGroup().getId().toString() : null)
                .groupName(hw.getGroup() != null ? hw.getGroup().getName() : null)
                .studentId(hw.getStudent() != null ? hw.getStudent().getId().toString() : null)
                .studentFullName(hw.getStudent() != null ? hw.getStudent().getFullName() : null)
                .lessonId(hw.getLesson() != null ? hw.getLesson().getId().toString() : null)
                .assignedDate(hw.getAssignedDate())
                .submissionCount(submissionCount)
                .createdAt(hw.getCreatedAt())
                .build();
    }

    private HomeworkDetailResponse toDetail(Homework hw, List<HomeworkSubmission> submissions) {
        List<UUID> fileIds = hw.getAttachments().stream()
                .map(HomeworkAttachment::getFileId).toList();
        return HomeworkDetailResponse.builder()
                .id(hw.getId().toString())
                .title(hw.getTitle())
                .description(hw.getDescription())
                .assignedDate(hw.getAssignedDate())
                .groupId(hw.getGroup() != null ? hw.getGroup().getId().toString() : null)
                .groupName(hw.getGroup() != null ? hw.getGroup().getName() : null)
                .studentId(hw.getStudent() != null ? hw.getStudent().getId().toString() : null)
                .studentFullName(hw.getStudent() != null ? hw.getStudent().getFullName() : null)
                .lessonId(hw.getLesson() != null ? hw.getLesson().getId().toString() : null)
                .createdAt(hw.getCreatedAt())
                .updatedAt(hw.getUpdatedAt())
                .attachmentFileIds(fileIds)
                .submissionCount(submissions.size())
                .submissions(submissions.stream().map(this::toSubmissionResponse).toList())
                .build();
    }

    private HomeworkSubmissionResponse toSubmissionResponse(HomeworkSubmission sub) {
        List<UUID> fileIds = submissionFileRepository
                .findAllBySubmissionId(sub.getId()).stream()
                .map(HomeworkSubmissionFile::getFileId).toList();
        return HomeworkSubmissionResponse.builder()
                .id(sub.getId().toString())
                .studentId(sub.getStudent().getId().toString())
                .studentFirstName(sub.getStudent().getFirstName())
                .studentLastName(sub.getStudent().getLastName())
                .status(sub.getStatus().name())
                .score(sub.getScore())
                .teacherComment(sub.getTeacherComment())
                .submittedAt(sub.getSubmittedAt())
                .reviewedAt(sub.getReviewedAt())
                .fileIds(fileIds)
                .build();
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }
}
