package com.edubook.edubook_backend.dto.response;

import com.edubook.edubook_backend.model.Annotation;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;

@Slf4j
@Data
@Builder
public class AnnotationResponse {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private Long id;
    private Long bookId;
    private Integer pageNumber;
    private String annotationType;
    /** Parsed back to JSON node so the Android client receives a proper object, not a string */
    private JsonNode annotationData;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static AnnotationResponse from(Annotation a) {
        JsonNode dataNode = parseData(a.getAnnotationData());
        return AnnotationResponse.builder()
                .id(a.getId())
                .bookId(a.getBook().getId())
                .pageNumber(a.getPageNumber())
                .annotationType(a.getAnnotationType())
                .annotationData(dataNode)
                .createdAt(a.getCreatedAt())
                .updatedAt(a.getUpdatedAt())
                .build();
    }

    private static JsonNode parseData(String raw) {
        if (raw == null) return MAPPER.nullNode();
        try {
            return MAPPER.readTree(raw);
        } catch (JsonProcessingException e) {
            log.warn("Annotation data is not valid JSON — returning as text node");
            return MAPPER.getNodeFactory().textNode(raw);
        }
    }
}
