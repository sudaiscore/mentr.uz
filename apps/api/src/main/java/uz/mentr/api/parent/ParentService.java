package uz.mentr.api.parent;

import uz.mentr.api.parent.dto.ParentChildResponse;
import uz.mentr.api.parent.dto.ParentMeResponse;

import java.util.List;
import java.util.UUID;

public interface ParentService {
    ParentMeResponse getMyProfile(UUID userId);
    List<ParentChildResponse> listMyChildren(UUID userId);
}
