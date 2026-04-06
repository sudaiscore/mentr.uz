package uz.mentr.api.admin;

import uz.mentr.api.admin.dto.AdminDashboardResponse;
import uz.mentr.api.admin.dto.AdminTeacherDetailResponse;
import uz.mentr.api.admin.dto.AdminTeacherPageResponse;
import uz.mentr.api.admin.dto.CreateAdminTeacherRequest;

import java.util.UUID;

public interface AdminService {

    AdminDashboardResponse getDashboard();

    AdminTeacherPageResponse listTeachers(String search, int page, int size);

    AdminTeacherDetailResponse getTeacher(UUID teacherId);

    AdminTeacherDetailResponse createTeacher(UUID adminUserId, CreateAdminTeacherRequest request);

    AdminTeacherDetailResponse activateTeacher(UUID adminUserId, UUID teacherId);

    AdminTeacherDetailResponse suspendTeacher(UUID adminUserId, UUID teacherId);
}
