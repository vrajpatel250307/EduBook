package com.edubook.backend.controller;

import com.edubook.backend.dto.request.AnnotationRequest;
import com.edubook.backend.dto.response.AnnotationResponse;
import com.edubook.backend.dto.response.ApiResponse;
import com.edubook.backend.entity.User;
import com.edubook.backend.service.AnnotationService;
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
@RequestMapping("/api/annotations")
@RequiredArgsConstructor
public class AnnotationController {

    private final AnnotationService annotationService;
    private final AuthUtil authUtil;

    @GetMapping("/{bookId}/{pageNumber}")
    public ResponseEntity<ApiResponse<List<AnnotationResponse>>> getAnnotations(
            @PathVariable Long bookId,
            @PathVariable Integer pageNumber,
            @AuthenticationPrincipal UserDetails userDetails) {

        User user = authUtil.resolveUser(userDetails);
        List<AnnotationResponse> data = annotationService.getAnnotations(user.getId(), bookId, pageNumber);
        return ResponseEntity.ok(ApiResponse.success("Annotations retrieved", data));
    }

    @PostMapping("/{bookId}")
    public ResponseEntity<ApiResponse<AnnotationResponse>> saveAnnotation(
            @PathVariable Long bookId,
            @Valid @RequestBody AnnotationRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        User user = authUtil.resolveUser(userDetails);
        AnnotationResponse data = annotationService.saveAnnotation(user.getId(), bookId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Annotation saved", data));
    }

    @DeleteMapping("/{annotationId}")
    public ResponseEntity<ApiResponse<Void>> deleteAnnotation(
            @PathVariable Long annotationId,
            @AuthenticationPrincipal UserDetails userDetails) {

        User user = authUtil.resolveUser(userDetails);
        annotationService.deleteAnnotation(annotationId, user.getId());
        return ResponseEntity.ok(ApiResponse.success("Annotation deleted"));
    }
}
