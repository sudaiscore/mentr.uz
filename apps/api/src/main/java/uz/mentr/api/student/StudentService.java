package uz.mentr.api.student;

import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.student.dto.*;

import java.util.UUID;

public interface StudentService {
    StudentPageResponse list(UUID userId, String search, StudentStatus status, int page, int size);
    StudentDetailResponse create(UUID userId, CreateStudentRequest request);
    StudentDetailResponse get(AuthenticatedPrincipal principal, UUID studentId);
    StudentDetailResponse update(UUID userId, UUID studentId, UpdateStudentRequest request);
}
