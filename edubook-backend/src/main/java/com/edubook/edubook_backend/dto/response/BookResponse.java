package com.edubook.edubook_backend.dto.response;

import com.edubook.edubook_backend.model.Book;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class BookResponse {

    private Long id;
    private String title;
    private String author;
    private String category;
    private String subcategory;
    private String description;
    private String coverUrl;
    private String driveFileId;
    private Double fileSizeMb;
    private Integer pageCount;
    private String language;
    private String accessLevel;
    private Long downloadCount;
    private LocalDateTime createdAt;

    /** Populated per-user when the caller is authenticated (false by default) */
    private boolean isDownloaded;

    public static BookResponse from(Book book) {
        return BookResponse.builder()
                .id(book.getId())
                .title(book.getTitle())
                .author(book.getAuthor())
                .category(book.getCategory())
                .subcategory(book.getSubcategory())
                .description(book.getDescription())
                .coverUrl(book.getCoverImageUrl())
                .driveFileId(book.getDriveFileId())
                .fileSizeMb(book.getFileSizeMb())
                .pageCount(book.getPageCount())
                .language(book.getLanguage())
                .accessLevel(book.getAccessLevel())
                .downloadCount(book.getDownloadCount())
                .createdAt(book.getCreatedAt())
                .isDownloaded(false)
                .build();
    }

    public static BookResponse from(Book book, boolean isDownloaded) {
        BookResponse response = from(book);
        response.setDownloaded(isDownloaded);
        return response;
    }
}
