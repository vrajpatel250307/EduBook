package com.edubook.edubook_backend.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AiResponse {
    private String answer;
    private Long bookId;
    private Integer pageContext;
    private String provider;
}
