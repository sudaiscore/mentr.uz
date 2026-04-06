package uz.mentr.api.teacher;

import uz.mentr.api.teacher.dto.TeacherMeResponse;
import uz.mentr.api.teacher.dto.UpdateTeacherProfileRequest;

import java.util.UUID;

public interface TeacherService {
    TeacherMeResponse getMyProfile(UUID userId);
    TeacherMeResponse updateMyProfile(UUID userId, UpdateTeacherProfileRequest request);
}
