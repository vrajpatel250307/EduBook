package com.edubook.edubook_backend.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class AiRequest {

    private Long bookId;

    @NotBlank(message = "question is required")
    @Size(max = 2000, message = "question must be 2000 characters or fewer")
    private String question;

    private Integer pageContext;

    /** Prior turns supplied by the client to maintain conversation context */
    private List<MessageDto> conversationHistory = new ArrayList<>();

    @Data
    public static class MessageDto {
        private String role;    // "user" or "assistant"
        private String content;
    }
}
