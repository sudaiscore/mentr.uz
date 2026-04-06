package uz.mentr.api.test.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class EnterTestResultsRequest {

    @NotEmpty(message = "Results list cannot be empty")
    @Valid
    private List<TestResultItemRequest> results;
}
