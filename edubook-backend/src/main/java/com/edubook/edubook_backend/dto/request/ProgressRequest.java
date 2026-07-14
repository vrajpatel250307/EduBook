package com.edubook.edubook_backend.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ProgressRequest {

    @NotNull(message = "currentPage is required")
    @Min(value = 1, message = "currentPage must be at least 1")
    private Integer currentPage;

    @NotNull(message = "totalPages is required")
    @Min(value = 1, message = "totalPages must be at least 1")
    private Integer totalPages;
}
