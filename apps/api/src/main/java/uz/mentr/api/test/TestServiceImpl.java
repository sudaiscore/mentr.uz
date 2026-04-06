package uz.mentr.api.test;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.mentr.api.access.AccessScopeService;
import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.common.exception.ApiException;
import uz.mentr.api.group.GroupRepository;
import uz.mentr.api.group.GroupStudentRepository;
import uz.mentr.api.notification.NotificationService;
import uz.mentr.api.student.StudentRepository;
import uz.mentr.api.teacher.TeacherServiceImpl;
import uz.mentr.api.test.dto.*;
import uz.mentr.api.user.UserRole;
import uz.mentr.api.user.profile.StudentProfile;
import uz.mentr.api.user.profile.TeacherProfile;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TestServiceImpl implements TestService {

    private final TestRepository testRepository;
    private final TestResultRepository testResultRepository;
    private final GroupRepository groupRepository;
    private final GroupStudentRepository groupStudentRepository;
    private final StudentRepository studentRepository;
    private final TeacherServiceImpl teacherService;
    private final NotificationService notificationService;
    private final AccessScopeService accessScopeService;

    @Override
    @Transactional(readOnly = true)
    public TestPageResponse list(AuthenticatedPrincipal principal, UUID groupId, UUID studentId, int page, int size) {
        size = Math.min(size, 100);

        if (principal.role() == UserRole.TEACHER) {
            TeacherProfile teacher = teacherService.resolveTeacher(principal.userId());
            Page<Test> testPage = testRepository.searchByTeacher(
                    teacher.getId(), groupId, studentId, PageRequest.of(page, size));

            return TestPageResponse.builder()
                    .content(testPage.getContent().stream().map(this::toTeacherListItem).toList())
                    .page(page)
                    .size(size)
                    .totalElements(testPage.getTotalElements())
                    .totalPages(testPage.getTotalPages())
                    .last(testPage.isLast())
                    .build();
        }

        if (groupId != null) {
            throw ApiException.badRequest("groupId filter is only available to teachers");
        }

        StudentProfile viewer = resolveViewerStudent(principal, studentId);
        UUID activeGroupId = findActiveGroupId(viewer);

        Page<Test> testPage = testRepository.searchVisibleToStudent(
                viewer.getTeacher().getId(),
                viewer.getId(),
                activeGroupId,
                PageRequest.of(page, size)
        );

        return TestPageResponse.builder()
                .content(testPage.getContent().stream().map(test -> toVisibleListItem(test, viewer)).toList())
                .page(page)
                .size(size)
                .totalElements(testPage.getTotalElements())
                .totalPages(testPage.getTotalPages())
                .last(testPage.isLast())
                .build();
    }

    @Override
    @Transactional
    public TestDetailResponse create(UUID userId, CreateTestRequest request) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);
        validateTarget(request.getGroupId(), request.getStudentId());

        Test test = new Test();
        test.setTeacher(teacher);
        test.setTitle(request.getTitle().trim());
        test.setTestDate(request.getTestDate());
        test.setMode(request.getMode());
        test.setGradingType(request.getGradingType());
        test.setMaxScore(request.getMaxScore());
        test.setNotes(blankToNull(request.getNotes()));
        test.setCreatedByUserId(userId);

        if (request.getGroupId() != null) {
            test.setGroup(groupRepository.findByIdAndTeacherId(request.getGroupId(), teacher.getId())
                    .orElseThrow(() -> ApiException.notFound("Group not found")));
        } else {
            test.setStudent(studentRepository.findByIdAndTeacherId(request.getStudentId(), teacher.getId())
                    .orElseThrow(() -> ApiException.notFound("Student not found")));
        }

        test = testRepository.save(test);
        return toDetail(test, List.of());
    }

    @Override
    @Transactional(readOnly = true)
    public TestDetailResponse get(AuthenticatedPrincipal principal, UUID testId) {
        if (principal.role() == UserRole.TEACHER) {
            TeacherProfile teacher = teacherService.resolveTeacher(principal.userId());
            Test test = findOwned(testId, teacher.getId());
            List<TestResult> results = testResultRepository.findAllByTestIdAndTeacherId(testId, teacher.getId());
            return toDetail(test, results);
        }

        Test test = testRepository.findById(testId)
                .orElseThrow(() -> ApiException.notFound("Test not found"));

        return switch (principal.role()) {
            case STUDENT -> {
                StudentProfile student = accessScopeService.resolveStudentSelf(principal.userId());
                assertTestVisibleToStudent(test, student);
                List<TestResult> visibleResults = findVisibleResults(test, List.of(student));
                yield toDetail(test, visibleResults);
            }
            case PARENT -> {
                List<StudentProfile> visibleChildren = accessScopeService.listLinkedChildren(principal.userId()).stream()
                        .filter(child -> isTestVisibleToStudent(test, child))
                        .toList();
                if (visibleChildren.isEmpty()) {
                    throw ApiException.notFound("Test not found");
                }
                List<TestResult> visibleResults = findVisibleResults(test, visibleChildren);
                yield toDetail(test, visibleResults);
            }
            default -> throw ApiException.forbidden("Access denied");
        };
    }

    @Override
    @Transactional
    public TestDetailResponse update(UUID userId, UUID testId, UpdateTestRequest request) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);
        Test test = findOwned(testId, teacher.getId());

        if (request.getTitle() != null) test.setTitle(request.getTitle().trim());
        if (request.getTestDate() != null) test.setTestDate(request.getTestDate());
        if (request.getMode() != null) test.setMode(request.getMode());
        if (request.getGradingType() != null) test.setGradingType(request.getGradingType());
        if (request.getMaxScore() != null) test.setMaxScore(request.getMaxScore());
        if (request.getNotes() != null) test.setNotes(blankToNull(request.getNotes()));

        test = testRepository.save(test);
        List<TestResult> results = testResultRepository.findAllByTestIdAndTeacherId(testId, teacher.getId());
        return toDetail(test, results);
    }

    @Override
    @Transactional
    public List<TestResultResponse> enterResults(UUID userId, UUID testId,
                                                 EnterTestResultsRequest request) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);
        Test test = findOwned(testId, teacher.getId());

        Set<UUID> eligibleIds = resolveEligibleStudentIds(test, teacher.getId());
        Set<UUID> requestedIds = request.getResults().stream()
                .map(TestResultItemRequest::getStudentId).collect(Collectors.toSet());

        Set<UUID> invalid = new HashSet<>(requestedIds);
        invalid.removeAll(eligibleIds);
        if (!invalid.isEmpty()) {
            throw ApiException.badRequest(
                    "Students not eligible for this test (wrong group, left group, or cross-tenant): " + invalid);
        }

        Map<UUID, TestResult> existingByStudentId = testResultRepository
                .findAllByTestIdAndStudentIdIn(testId, requestedIds)
                .stream()
                .collect(Collectors.toMap(r -> r.getStudent().getId(), r -> r));

        Map<UUID, StudentProfile> studentsById = studentRepository
                .findAllById(requestedIds)
                .stream()
                .collect(Collectors.toMap(StudentProfile::getId, s -> s));

        Test finalTest = test;
        List<TestResult> toSave = request.getResults().stream().map(item -> {
            TestResult result = existingByStudentId.get(item.getStudentId());
            if (result == null) {
                result = new TestResult();
                result.setTeacher(teacher);
                result.setTest(finalTest);
                result.setStudent(studentsById.get(item.getStudentId()));
            }
            result.setScore(item.getScore());
            result.setPercentValue(item.getPercentValue());
            result.setTeacherComment(item.getTeacherComment());
            return result;
        }).toList();

        testResultRepository.saveAll(toSave);

        if (test.isGroupTest()) {
            recomputeRanks(testId);
        }

        List<StudentProfile> affectedStudents = requestedIds.stream()
                .map(studentsById::get)
                .filter(Objects::nonNull)
                .toList();
        notificationService.notifyTestResultsPublished(teacher, test, affectedStudents);

        return testResultRepository.findAllByTestIdAndTeacherId(testId, teacher.getId())
                .stream().map(this::toResultResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TestRankingItemResponse> getRanking(AuthenticatedPrincipal principal, UUID testId) {
        if (principal.role() == UserRole.TEACHER) {
            TeacherProfile teacher = teacherService.resolveTeacher(principal.userId());
            return mapRanking(findOwned(testId, teacher.getId()), teacher.getId(), null);
        }

        Test test = testRepository.findById(testId)
                .orElseThrow(() -> ApiException.notFound("Test not found"));

        return switch (principal.role()) {
            case STUDENT -> {
                StudentProfile student = accessScopeService.resolveStudentSelf(principal.userId());
                assertTestVisibleToStudent(test, student);
                yield mapRanking(test, test.getTeacher().getId(), Set.of(student.getId()));
            }
            case PARENT -> {
                List<StudentProfile> visibleChildren = accessScopeService.listLinkedChildren(principal.userId()).stream()
                        .filter(child -> isTestVisibleToStudent(test, child))
                        .toList();
                if (visibleChildren.isEmpty()) {
                    throw ApiException.notFound("Test not found");
                }
                Set<UUID> visibleStudentIds = visibleChildren.stream()
                        .map(StudentProfile::getId)
                        .collect(Collectors.toSet());
                yield mapRanking(test, test.getTeacher().getId(), visibleStudentIds);
            }
            default -> throw ApiException.forbidden("Access denied");
        };
    }

    private List<TestRankingItemResponse> mapRanking(Test test, UUID teacherId, Set<UUID> visibleStudentIds) {
        return testResultRepository.findRankingByTestId(test.getId(), teacherId).stream()
                .filter(result -> visibleStudentIds == null || visibleStudentIds.contains(result.getStudent().getId()))
                .map(r -> {
                    double eff = r.effectiveScore();
                    int rank = r.getRankInGroup() != null ? r.getRankInGroup() : 1;
                    return TestRankingItemResponse.builder()
                            .rank(rank)
                            .studentId(r.getStudent().getId().toString())
                            .studentFirstName(r.getStudent().getFirstName())
                            .studentLastName(r.getStudent().getLastName())
                            .score(r.getScore())
                            .percentValue(r.getPercentValue())
                            .effectiveScore(BigDecimal.valueOf(eff))
                            .teacherComment(r.getTeacherComment())
                            .build();
                })
                .toList();
    }

    private Test findOwned(UUID testId, UUID teacherId) {
        return testRepository.findByIdAndTeacherId(testId, teacherId)
                .orElseThrow(() -> ApiException.notFound("Test not found"));
    }

    private StudentProfile resolveViewerStudent(AuthenticatedPrincipal principal, UUID requestedStudentId) {
        return switch (principal.role()) {
            case PARENT -> {
                if (requestedStudentId == null) {
                    throw ApiException.badRequest("studentId is required for parent test queries");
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
            throw ApiException.badRequest("Exactly one of groupId or studentId must be provided");
        }
    }

    private Set<UUID> resolveEligibleStudentIds(Test test, UUID teacherId) {
        if (test.isGroupTest()) {
            return groupStudentRepository
                    .findActiveMembersByGroupId(test.getGroup().getId(), teacherId)
                    .stream()
                    .map(gs -> gs.getStudent().getId())
                    .collect(Collectors.toSet());
        }
        return Set.of(test.getStudent().getId());
    }

    private void recomputeRanks(UUID testId) {
        List<TestResult> all = testResultRepository.findAllByTestId(testId);
        if (all.isEmpty()) return;

        List<TestResult> sorted = new ArrayList<>(all);
        sorted.sort((a, b) -> Double.compare(b.effectiveScore(), a.effectiveScore()));

        int denseRank = 0;
        Double prevScore = null;

        for (TestResult result : sorted) {
            double cur = result.effectiveScore();
            if (prevScore == null || cur < prevScore) {
                denseRank++;
                prevScore = cur;
            }
            result.setRankInGroup(denseRank);
        }

        testResultRepository.saveAll(sorted);
    }

    private void assertTestVisibleToStudent(Test test, StudentProfile student) {
        if (!isTestVisibleToStudent(test, student)) {
            throw ApiException.notFound("Test not found");
        }
    }

    private boolean isTestVisibleToStudent(Test test, StudentProfile student) {
        if (!student.getTeacher().getId().equals(test.getTeacher().getId())) {
            return false;
        }

        if (test.getStudent() != null) {
            return test.getStudent().getId().equals(student.getId());
        }

        if (test.getGroup() != null) {
            return groupStudentRepository.findActiveByStudentId(student.getId(), student.getTeacher().getId())
                    .map(membership -> membership.getGroup().getId().equals(test.getGroup().getId()))
                    .orElse(false);
        }

        return false;
    }

    private List<TestResult> findVisibleResults(Test test, List<StudentProfile> students) {
        if (students.isEmpty()) {
            return List.of();
        }

        Set<UUID> visibleStudentIds = students.stream().map(StudentProfile::getId).collect(Collectors.toSet());
        return testResultRepository.findAllByTestIdAndTeacherId(test.getId(), test.getTeacher().getId())
                .stream()
                .filter(result -> visibleStudentIds.contains(result.getStudent().getId()))
                .toList();
    }

    private TestListItemResponse toTeacherListItem(Test t) {
        int resultCount = testResultRepository.findAllByTestIdAndTeacherId(
                t.getId(), t.getTeacher().getId()).size();
        return TestListItemResponse.builder()
                .id(t.getId().toString())
                .title(t.getTitle())
                .testDate(t.getTestDate())
                .mode(t.getMode().name())
                .gradingType(t.getGradingType().name())
                .maxScore(t.getMaxScore())
                .groupId(t.getGroup() != null ? t.getGroup().getId().toString() : null)
                .groupName(t.getGroup() != null ? t.getGroup().getName() : null)
                .studentId(t.getStudent() != null ? t.getStudent().getId().toString() : null)
                .studentFullName(t.getStudent() != null ? t.getStudent().getFullName() : null)
                .resultCount(resultCount)
                .createdAt(t.getCreatedAt())
                .build();
    }

    private TestListItemResponse toVisibleListItem(Test t, StudentProfile viewer) {
        int resultCount = testResultRepository.findByTestIdAndStudentId(t.getId(), viewer.getId())
                .map(ignore -> 1)
                .orElse(0);
        return TestListItemResponse.builder()
                .id(t.getId().toString())
                .title(t.getTitle())
                .testDate(t.getTestDate())
                .mode(t.getMode().name())
                .gradingType(t.getGradingType().name())
                .maxScore(t.getMaxScore())
                .groupId(t.getGroup() != null ? t.getGroup().getId().toString() : null)
                .groupName(t.getGroup() != null ? t.getGroup().getName() : null)
                .studentId(t.getStudent() != null ? t.getStudent().getId().toString() : null)
                .studentFullName(t.getStudent() != null ? t.getStudent().getFullName() : null)
                .resultCount(resultCount)
                .createdAt(t.getCreatedAt())
                .build();
    }

    private TestDetailResponse toDetail(Test t, List<TestResult> results) {
        return TestDetailResponse.builder()
                .id(t.getId().toString())
                .title(t.getTitle())
                .testDate(t.getTestDate())
                .mode(t.getMode().name())
                .gradingType(t.getGradingType().name())
                .maxScore(t.getMaxScore())
                .notes(t.getNotes())
                .groupId(t.getGroup() != null ? t.getGroup().getId().toString() : null)
                .groupName(t.getGroup() != null ? t.getGroup().getName() : null)
                .studentId(t.getStudent() != null ? t.getStudent().getId().toString() : null)
                .studentFullName(t.getStudent() != null ? t.getStudent().getFullName() : null)
                .resultCount(results.size())
                .createdAt(t.getCreatedAt())
                .updatedAt(t.getUpdatedAt())
                .results(results.stream().map(this::toResultResponse).toList())
                .build();
    }

    private TestResultResponse toResultResponse(TestResult r) {
        return TestResultResponse.builder()
                .id(r.getId().toString())
                .studentId(r.getStudent().getId().toString())
                .studentFirstName(r.getStudent().getFirstName())
                .studentLastName(r.getStudent().getLastName())
                .score(r.getScore())
                .percentValue(r.getPercentValue())
                .rankInGroup(r.getRankInGroup())
                .teacherComment(r.getTeacherComment())
                .createdAt(r.getCreatedAt())
                .updatedAt(r.getUpdatedAt())
                .build();
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }
}
