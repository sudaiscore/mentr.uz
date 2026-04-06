package uz.mentr.api.parent;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.mentr.api.access.AccessScopeService;
import uz.mentr.api.parent.dto.ParentChildResponse;
import uz.mentr.api.parent.dto.ParentMeResponse;
import uz.mentr.api.parentlink.StudentParent;
import uz.mentr.api.user.profile.ParentProfile;
import uz.mentr.api.user.profile.StudentProfile;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ParentServiceImpl implements ParentService {

    private final AccessScopeService accessScopeService;

    @Override
    @Transactional(readOnly = true)
    public ParentMeResponse getMyProfile(UUID userId) {
        ParentProfile profile = accessScopeService.resolveParent(userId);
        return ParentMeResponse.builder()
                .id(profile.getId().toString())
                .userId(profile.getUser().getId().toString())
                .fullName(profile.getFullName())
                .phone(profile.getUser().getPhone())
                .createdAt(profile.getCreatedAt())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ParentChildResponse> listMyChildren(UUID userId) {
        return accessScopeService.listChildLinks(userId).stream()
                .map(StudentParent::getStudent)
                .map(this::toChildResponse)
                .toList();
    }

    private ParentChildResponse toChildResponse(StudentProfile student) {
        return ParentChildResponse.builder()
                .id(student.getId().toString())
                .firstName(student.getFirstName())
                .lastName(student.getLastName())
                .fullName(student.getFullName())
                .phone(student.getPhone())
                .status(student.getStatus().name())
                .createdAt(student.getCreatedAt())
                .updatedAt(student.getUpdatedAt())
                .notes(null)
                .hasUserAccount(student.getUser() != null)
                .build();
    }
}

