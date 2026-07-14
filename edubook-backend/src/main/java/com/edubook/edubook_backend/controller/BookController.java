package com.edubook.edubook_backend.controller;

import com.edubook.edubook_backend.dto.request.BookRequest;
import com.edubook.edubook_backend.dto.response.ApiResponse;
import com.edubook.edubook_backend.dto.response.BookResponse;
import com.edubook.edubook_backend.dto.response.PagedBooksResponse;
import com.edubook.edubook_backend.service.BookService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class BookController {

    private final BookService bookService;

    // -----------------------------------------------------------------------
    // Public (JWT-authenticated) book endpoints
    // -----------------------------------------------------------------------

    @GetMapping("/api/books")
    public ResponseEntity<ApiResponse<PagedBooksResponse>> getAllBooks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails) {

        PagedBooksResponse data = bookService.getAllBooks(page, size, email(userDetails));
        return ResponseEntity.ok(ApiResponse.success("Books retrieved", data));
    }

    @GetMapping("/api/books/{id}")
    public ResponseEntity<ApiResponse<BookResponse>> getBook(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {

        BookResponse data = bookService.getBookById(id, email(userDetails));
        return ResponseEntity.ok(ApiResponse.success("Book retrieved", data));
    }

    @GetMapping("/api/books/search")
    public ResponseEntity<ApiResponse<PagedBooksResponse>> searchBooks(
            @RequestParam("q") String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails) {

        PagedBooksResponse data = bookService.searchBooks(query, page, size, email(userDetails));
        return ResponseEntity.ok(ApiResponse.success("Search results", data));
    }

    @GetMapping("/api/books/category/{category}")
    public ResponseEntity<ApiResponse<PagedBooksResponse>> getByCategory(
            @PathVariable String category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserDetails userDetails) {

        PagedBooksResponse data = bookService.getBooksByCategory(category, page, size, email(userDetails));
        return ResponseEntity.ok(ApiResponse.success("Books by category", data));
    }

    @GetMapping("/api/books/featured")
    public ResponseEntity<ApiResponse<List<BookResponse>>> getFeatured(
            @AuthenticationPrincipal UserDetails userDetails) {

        List<BookResponse> data = bookService.getFeaturedBooks(email(userDetails));
        return ResponseEntity.ok(ApiResponse.success("Featured books", data));
    }

    // -----------------------------------------------------------------------
    // Admin-only book management endpoints
    // -----------------------------------------------------------------------

    @PostMapping("/api/admin/books")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<BookResponse>> addBook(
            @Valid @RequestBody BookRequest request) {

        BookResponse data = bookService.addBook(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Book added", data));
    }

    @PutMapping("/api/admin/books/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<BookResponse>> updateBook(
            @PathVariable Long id,
            @Valid @RequestBody BookRequest request) {

        BookResponse data = bookService.updateBook(id, request);
        return ResponseEntity.ok(ApiResponse.success("Book updated", data));
    }

    @DeleteMapping("/api/admin/books/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteBook(@PathVariable Long id) {
        bookService.deleteBook(id);
        return ResponseEntity.ok(ApiResponse.success("Book deleted (soft)"));
    }

    // -----------------------------------------------------------------------

    private String email(UserDetails userDetails) {
        return userDetails != null ? userDetails.getUsername() : null;
    }
}
