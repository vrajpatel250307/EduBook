package com.edubook.edubook_backend.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class BookmarkRequest {

    @NotNull(message = "pageNumber is required")
    @Min(value = 1, message = "pageNumber must be at least 1")
    private Integer pageNumber;

    @Size(max = 200, message = "Label must be 200 characters or fewer")
    private String label;
}
