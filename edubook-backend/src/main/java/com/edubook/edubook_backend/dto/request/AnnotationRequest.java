package com.edubook.edubook_backend.dto.request;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class AnnotationRequest {

    @NotNull(message = "pageNumber is required")
    @Min(value = 1, message = "pageNumber must be at least 1")
    private Integer pageNumber;

    @NotBlank(message = "annotationType is required")
    @Pattern(
        regexp = "highlight|note|drawing|underline",
        message = "annotationType must be one of: highlight, note, drawing, underline"
    )
    private String annotationType;

    /**
     * Free-form JSON payload from the Android client.
     * Stored as-is (serialized back to TEXT) — backend treats it as opaque.
     */
    @NotNull(message = "annotationData is required")
    private JsonNode annotationData;
}
