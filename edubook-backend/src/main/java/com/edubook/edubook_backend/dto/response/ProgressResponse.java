package com.edubook.edubook_backend.dto.response;

import com.edubook.edubook_backend.model.ReadingProgress;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ProgressResponse {

    private Long bookId;
    private String bookTitle;
    private String coverUrl;
    private Integer currentPage;
    private Integer totalPages;
    private Double percentComplete;
    private LocalDateTime lastReadAt;
    private LocalDateTime startedAt;

    public static ProgressResponse from(ReadingProgress rp) {
        return ProgressResponse.builder()
                .bookId(rp.getBook().getId())
                .bookTitle(rp.getBook().getTitle())
                .coverUrl(rp.getBook().getCoverImageUrl())
                .currentPage(rp.getCurrentPage())
                .totalPages(rp.getBook().getPageCount())
                .percentComplete(rp.getProgressPercent())
                .lastReadAt(rp.getLastReadAt())
                .startedAt(rp.getStartedAt())
                .build();
    }
}
