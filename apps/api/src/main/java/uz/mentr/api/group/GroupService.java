package uz.mentr.api.group;

import uz.mentr.api.group.dto.*;

import java.util.UUID;

public interface GroupService {
    GroupPageResponse list(UUID userId, String search, GroupStatus status, int page, int size);
    GroupDetailResponse create(UUID userId, CreateGroupRequest request);
    GroupDetailResponse get(UUID userId, UUID groupId);
    GroupDetailResponse update(UUID userId, UUID groupId, UpdateGroupRequest request);
    GroupStudentItemResponse addStudent(UUID userId, UUID groupId, AddStudentToGroupRequest request);
    void removeStudent(UUID userId, UUID groupId, UUID studentId);
}
