package com.edubook.edubook_backend.dto.response;

import com.edubook.edubook_backend.model.Bookmark;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class BookmarkResponse {

    private Long id;
    private Long bookId;
    private String bookTitle;
    private Integer pageNumber;
    private String label;
    private LocalDateTime createdAt;

    public static BookmarkResponse from(Bookmark bm) {
        return BookmarkResponse.builder()
                .id(bm.getId())
                .bookId(bm.getBook().getId())
                .bookTitle(bm.getBook().getTitle())
                .pageNumber(bm.getPageNumber())
                .label(bm.getLabel())
                .createdAt(bm.getCreatedAt())
                .build();
    }
}
