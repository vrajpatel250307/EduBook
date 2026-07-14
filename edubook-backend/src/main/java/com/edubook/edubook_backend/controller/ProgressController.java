package com.edubook.edubook_backend.controller;

import com.edubook.edubook_backend.dto.request.ProgressRequest;
import com.edubook.edubook_backend.dto.response.ApiResponse;
import com.edubook.edubook_backend.dto.response.ProgressResponse;
import com.edubook.edubook_backend.model.User;
import com.edubook.edubook_backend.service.ProgressService;
import com.edubook.edubook_backend.util.AuthUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/progress")
@RequiredArgsConstructor
public class ProgressController {

    private final ProgressService progressService;
    private final AuthUtil authUtil;

    /** "Continue Reading" — all books where user has progress past page 1, newest first */
    @GetMapping
    public ResponseEntity<ApiResponse<List<ProgressResponse>>> getContinueReading(
            @AuthenticationPrincipal UserDetails userDetails) {

        User user = authUtil.resolveUser(userDetails);
        List<ProgressResponse> data = progressService.getContinueReading(user.getId());
        return ResponseEntity.ok(ApiResponse.success("Reading progress retrieved", data));
    }

    @GetMapping("/{bookId}")
    public ResponseEntity<ApiResponse<ProgressResponse>> getProgress(
            @PathVariable Long bookId,
            @AuthenticationPrincipal UserDetails userDetails) {

        User user = authUtil.resolveUser(userDetails);
        ProgressResponse data = progressService.getProgress(user.getId(), bookId);
        return ResponseEntity.ok(ApiResponse.success("Progress retrieved", data));
    }

    @PostMapping("/{bookId}")
    public ResponseEntity<ApiResponse<ProgressResponse>> updateProgress(
            @PathVariable Long bookId,
            @Valid @RequestBody ProgressRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        User user = authUtil.resolveUser(userDetails);
        ProgressResponse data = progressService.upsertProgress(user.getId(), bookId, request);
        return ResponseEntity.ok(ApiResponse.success("Progress updated", data));
    }

    @DeleteMapping("/{bookId}")
    public ResponseEntity<ApiResponse<Void>> resetProgress(
            @PathVariable Long bookId,
            @AuthenticationPrincipal UserDetails userDetails) {

        User user = authUtil.resolveUser(userDetails);
        progressService.resetProgress(user.getId(), bookId);
        return ResponseEntity.ok(ApiResponse.success("Progress reset"));
    }
}
