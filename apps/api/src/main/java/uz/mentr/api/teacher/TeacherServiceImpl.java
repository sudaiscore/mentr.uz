package uz.mentr.api.teacher;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.mentr.api.common.exception.ApiException;
import uz.mentr.api.teacher.dto.TeacherMeResponse;
import uz.mentr.api.teacher.dto.UpdateTeacherProfileRequest;
import uz.mentr.api.user.profile.TeacherProfile;
import uz.mentr.api.user.profile.TeacherProfileRepository;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TeacherServiceImpl implements TeacherService {

    private final TeacherProfileRepository teacherProfileRepository;

    @Override
    @Transactional(readOnly = true)
    public TeacherMeResponse getMyProfile(UUID userId) {
        TeacherProfile profile = resolveTeacher(userId);
        return toResponse(profile);
    }

    @Override
    @Transactional
    public TeacherMeResponse updateMyProfile(UUID userId, UpdateTeacherProfileRequest request) {
        TeacherProfile profile = resolveTeacher(userId);
        profile.setFullName(request.getFullName());
        teacherProfileRepository.save(profile);
        return toResponse(profile);
    }

    // ─── Helpers ──────────────────────────────────────────────────────────

    public TeacherProfile resolveTeacher(UUID userId) {
        return teacherProfileRepository.findByUserId(userId)
                .orElseThrow(() -> ApiException.forbidden("Teacher profile not found for this user"));
    }

    private TeacherMeResponse toResponse(TeacherProfile p) {
        return TeacherMeResponse.builder()
                .id(p.getId().toString())
                .userId(p.getUser().getId().toString())
                .fullName(p.getFullName())
                .createdAt(p.getCreatedAt())
                .build();
    }
}
