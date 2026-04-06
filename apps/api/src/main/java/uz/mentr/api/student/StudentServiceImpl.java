package uz.mentr.api.student;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.mentr.api.access.AccessScopeService;
import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.common.exception.ApiException;
import uz.mentr.api.student.dto.*;
import uz.mentr.api.teacher.TeacherServiceImpl;
import uz.mentr.api.user.profile.StudentProfile;
import uz.mentr.api.user.profile.TeacherProfile;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StudentServiceImpl implements StudentService {

    private final StudentRepository studentRepository;
    private final TeacherServiceImpl teacherService;
    private final AccessScopeService accessScopeService;

    @Override
    @Transactional(readOnly = true)
    public StudentPageResponse list(UUID userId, String search, StudentStatus status,
                                    int page, int size) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);
        size = Math.min(size, 100);
        String normalizedSearch = blankToNull(search);
        PageRequest pageRequest = PageRequest.of(page, size);

        Page<StudentProfile> studentPage;
        if (normalizedSearch == null && status == null) {
            studentPage = studentRepository.findByTeacherIdOrderByLastNameAscFirstNameAsc(
                    teacher.getId(),
                    pageRequest
            );
        } else if (normalizedSearch == null) {
            studentPage = studentRepository.findByTeacherIdAndStatusOrderByLastNameAscFirstNameAsc(
                    teacher.getId(),
                    status,
                    pageRequest
            );
        } else if (status == null) {
            studentPage = studentRepository.searchByTeacherAndSearch(
                    teacher.getId(),
                    normalizedSearch,
                    pageRequest
            );
        } else {
            studentPage = studentRepository.searchByTeacherAndStatusAndSearch(
                    teacher.getId(),
                    status,
                    normalizedSearch,
                    pageRequest
            );
        }

        return StudentPageResponse.builder()
                .content(studentPage.getContent().stream().map(this::toListItem).toList())
                .page(page)
                .size(size)
                .totalElements(studentPage.getTotalElements())
                .totalPages(studentPage.getTotalPages())
                .last(studentPage.isLast())
                .build();
    }

    @Override
    @Transactional
    public StudentDetailResponse create(UUID userId, CreateStudentRequest request) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);

        StudentProfile student = new StudentProfile();
        student.setTeacher(teacher);
        student.setFirstName(request.getFirstName().trim());
        student.setLastName(request.getLastName().trim());
        student.setPhone(blankToNull(request.getPhone()));
        student.setNotes(blankToNull(request.getNotes()));
        student.setStatus(StudentStatus.ACTIVE);

        return toDetail(studentRepository.save(student));
    }

    @Override
    @Transactional(readOnly = true)
    public StudentDetailResponse get(AuthenticatedPrincipal principal, UUID studentId) {
        accessScopeService.assertSupportedReadRole(principal.role());
        StudentProfile student = accessScopeService.resolveAccessibleStudent(principal, studentId);
        return principal.role() == uz.mentr.api.user.UserRole.TEACHER
                ? toDetail(student)
                : toRestrictedDetail(student);
    }

    @Override
    @Transactional
    public StudentDetailResponse update(UUID userId, UUID studentId, UpdateStudentRequest request) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);
        StudentProfile student = findOwned(studentId, teacher.getId());

        if (request.getFirstName() != null) student.setFirstName(request.getFirstName().trim());
        if (request.getLastName()  != null) student.setLastName(request.getLastName().trim());
        if (request.getPhone()     != null) student.setPhone(blankToNull(request.getPhone()));
        if (request.getNotes()     != null) student.setNotes(blankToNull(request.getNotes()));
        if (request.getStatus()    != null) student.setStatus(request.getStatus());

        return toDetail(studentRepository.save(student));
    }

    private StudentProfile findOwned(UUID studentId, UUID teacherId) {
        return studentRepository.findByIdAndTeacherId(studentId, teacherId)
                .orElseThrow(() -> ApiException.notFound("Student not found"));
    }

    private StudentListItemResponse toListItem(StudentProfile s) {
        return StudentListItemResponse.builder()
                .id(s.getId().toString())
                .firstName(s.getFirstName())
                .lastName(s.getLastName())
                .fullName(s.getFullName())
                .phone(s.getPhone())
                .status(s.getStatus().name())
                .createdAt(s.getCreatedAt())
                .build();
    }

    private StudentDetailResponse toDetail(StudentProfile s) {
        return StudentDetailResponse.builder()
                .id(s.getId().toString())
                .firstName(s.getFirstName())
                .lastName(s.getLastName())
                .fullName(s.getFullName())
                .phone(s.getPhone())
                .status(s.getStatus().name())
                .notes(s.getNotes())
                .createdAt(s.getCreatedAt())
                .updatedAt(s.getUpdatedAt())
                .hasUserAccount(s.getUser() != null)
                .build();
    }

    private StudentDetailResponse toRestrictedDetail(StudentProfile s) {
        return StudentDetailResponse.builder()
                .id(s.getId().toString())
                .firstName(s.getFirstName())
                .lastName(s.getLastName())
                .fullName(s.getFullName())
                .phone(s.getPhone())
                .status(s.getStatus().name())
                .notes(null)
                .createdAt(s.getCreatedAt())
                .updatedAt(s.getUpdatedAt())
                .hasUserAccount(s.getUser() != null)
                .build();
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }
}

