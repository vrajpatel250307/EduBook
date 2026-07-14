package com.edubook.edubook_backend.dto.response;

import lombok.Builder;
import lombok.Data;
import org.springframework.data.domain.Page;

import java.util.List;

@Data
@Builder
public class PagedBooksResponse {

    private List<BookResponse> books;
    private int currentPage;
    private int totalPages;
    private long totalBooks;

    public static PagedBooksResponse from(Page<BookResponse> page) {
        return PagedBooksResponse.builder()
                .books(page.getContent())
                .currentPage(page.getNumber())
                .totalPages(page.getTotalPages())
                .totalBooks(page.getTotalElements())
                .build();
    }
}
