package uz.mentr.api.student.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/** Paginated student list response. */
@Data
@Builder
public class StudentPageResponse {
    private List<StudentListItemResponse> content;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;
    private boolean last;
}
