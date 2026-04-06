package uz.mentr.api.access;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.common.exception.ApiException;
import uz.mentr.api.parentlink.StudentParent;
import uz.mentr.api.parentlink.StudentParentRepository;
import uz.mentr.api.student.StudentRepository;
import uz.mentr.api.teacher.TeacherServiceImpl;
import uz.mentr.api.user.UserRole;
import uz.mentr.api.user.profile.ParentProfile;
import uz.mentr.api.user.profile.ParentProfileRepository;
import uz.mentr.api.user.profile.StudentProfile;
import uz.mentr.api.user.profile.TeacherProfile;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AccessScopeService {

    private final TeacherServiceImpl teacherService;
    private final ParentProfileRepository parentProfileRepository;
    private final StudentRepository studentRepository;
    private final StudentParentRepository studentParentRepository;

    @Transactional(readOnly = true)
    public TeacherProfile resolveTeacher(UUID userId) {
        return teacherService.resolveTeacher(userId);
    }

    @Transactional(readOnly = true)
    public ParentProfile resolveParent(UUID userId) {
        return parentProfileRepository.findByUserId(userId)
                .orElseThrow(() -> ApiException.forbidden("Parent profile not found for this user"));
    }

    @Transactional(readOnly = true)
    public StudentProfile resolveStudentSelf(UUID userId) {
        return studentRepository.findByUserId(userId)
                .orElseThrow(() -> ApiException.forbidden("No student profile linked to this account"));
    }

    @Transactional(readOnly = true)
    public StudentProfile resolveAccessibleStudent(AuthenticatedPrincipal principal, UUID studentId) {
        return switch (principal.role()) {
            case TEACHER -> resolveTeacherOwnedStudent(principal.userId(), studentId);
            case PARENT -> resolveLinkedChild(principal.userId(), studentId);
            case STUDENT -> resolveOwnStudent(principal.userId(), studentId);
            default -> throw ApiException.forbidden("Access denied");
        };
    }

    @Transactional(readOnly = true)
    public List<StudentProfile> listLinkedChildren(UUID parentUserId) {
        ParentProfile parent = resolveParent(parentUserId);
        return studentParentRepository.findAllStudentsByParentId(parent.getId());
    }

    @Transactional(readOnly = true)
    public Set<UUID> listLinkedChildIds(UUID parentUserId) {
        return listLinkedChildren(parentUserId).stream()
                .map(StudentProfile::getId)
                .collect(Collectors.toSet());
    }

    @Transactional(readOnly = true)
    public boolean isParentLinkedToStudent(UUID parentUserId, UUID studentId) {
        ParentProfile parent = resolveParent(parentUserId);
        return studentParentRepository.existsByParentIdAndStudentId(parent.getId(), studentId);
    }

    @Transactional(readOnly = true)
    public List<StudentParent> listChildLinks(UUID parentUserId) {
        ParentProfile parent = resolveParent(parentUserId);
        return studentParentRepository.findAllByParentId(parent.getId());
    }

    @Transactional(readOnly = true)
    public void assertSupportedReadRole(UserRole role) {
        if (role != UserRole.TEACHER && role != UserRole.PARENT && role != UserRole.STUDENT) {
            throw ApiException.forbidden("Access denied");
        }
    }

    private StudentProfile resolveTeacherOwnedStudent(UUID teacherUserId, UUID studentId) {
        TeacherProfile teacher = resolveTeacher(teacherUserId);
        return studentRepository.findByIdAndTeacherId(studentId, teacher.getId())
                .orElseThrow(() -> ApiException.notFound("Student not found"));
    }

    private StudentProfile resolveLinkedChild(UUID parentUserId, UUID studentId) {
        ParentProfile parent = resolveParent(parentUserId);
        return studentParentRepository.findByParentIdAndStudentId(parent.getId(), studentId)
                .map(StudentParent::getStudent)
                .orElseThrow(() -> ApiException.notFound("Student not found"));
    }

    private StudentProfile resolveOwnStudent(UUID studentUserId, UUID requestedStudentId) {
        StudentProfile student = resolveStudentSelf(studentUserId);
        if (!student.getId().equals(requestedStudentId)) {
            throw ApiException.notFound("Student not found");
        }
        return student;
    }
}
