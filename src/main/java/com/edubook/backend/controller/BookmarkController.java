package com.edubook.backend.controller;

import com.edubook.backend.dto.request.BookmarkRequest;
import com.edubook.backend.dto.response.ApiResponse;
import com.edubook.backend.dto.response.BookmarkResponse;
import com.edubook.backend.entity.User;
import com.edubook.backend.service.BookmarkService;
import com.edubook.backend.util.AuthUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookmarks")
@RequiredArgsConstructor
public class BookmarkController {

    private final BookmarkService bookmarkService;
    private final AuthUtil authUtil;

    @GetMapping("/{bookId}")
    public ResponseEntity<ApiResponse<List<BookmarkResponse>>> getBookmarks(
            @PathVariable Long bookId,
            @AuthenticationPrincipal UserDetails userDetails) {

        User user = authUtil.resolveUser(userDetails);
        List<BookmarkResponse> data = bookmarkService.getBookmarks(user.getId(), bookId);
        return ResponseEntity.ok(ApiResponse.success("Bookmarks retrieved", data));
    }

    @PostMapping("/{bookId}")
    public ResponseEntity<ApiResponse<BookmarkResponse>> addBookmark(
            @PathVariable Long bookId,
            @Valid @RequestBody BookmarkRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        User user = authUtil.resolveUser(userDetails);
        BookmarkResponse data = bookmarkService.addBookmark(user.getId(), bookId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Bookmark saved", data));
    }

    @DeleteMapping("/{bookmarkId}")
    public ResponseEntity<ApiResponse<Void>> deleteBookmark(
            @PathVariable Long bookmarkId,
            @AuthenticationPrincipal UserDetails userDetails) {

        User user = authUtil.resolveUser(userDetails);
        bookmarkService.deleteBookmark(bookmarkId, user.getId());
        return ResponseEntity.ok(ApiResponse.success("Bookmark removed"));
    }
}
