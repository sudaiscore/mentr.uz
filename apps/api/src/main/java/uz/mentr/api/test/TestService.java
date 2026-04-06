package uz.mentr.api.test;

import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.test.dto.*;

import java.util.List;
import java.util.UUID;

public interface TestService {
    TestPageResponse list(AuthenticatedPrincipal principal, UUID groupId, UUID studentId, int page, int size);
    TestDetailResponse create(UUID userId, CreateTestRequest request);
    TestDetailResponse get(AuthenticatedPrincipal principal, UUID testId);
    TestDetailResponse update(UUID userId, UUID testId, UpdateTestRequest request);
    List<TestResultResponse> enterResults(UUID userId, UUID testId, EnterTestResultsRequest request);
    List<TestRankingItemResponse> getRanking(AuthenticatedPrincipal principal, UUID testId);
}
