package com.edubook.backend.controller;

import com.edubook.backend.dto.request.AiRequest;
import com.edubook.backend.dto.response.AiResponse;
import com.edubook.backend.dto.response.ApiResponse;
import com.edubook.backend.entity.User;
import com.edubook.backend.service.AiProviderService;
import com.edubook.backend.util.AuthUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiProviderService aiProviderService;
    private final AuthUtil authUtil;

    @PostMapping("/ask")
    public ResponseEntity<ApiResponse<AiResponse>> ask(
            @Valid @RequestBody AiRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        User user = authUtil.resolveUser(userDetails);
        AiResponse data = aiProviderService.ask(user, request);
        return ResponseEntity.ok(ApiResponse.success("AI response", data));
    }

    @GetMapping("/status")
    public ResponseEntity<ApiResponse<Map<String, String>>> status(
            @AuthenticationPrincipal UserDetails userDetails) {

        authUtil.resolveUser(userDetails); // ensure authenticated
        return ResponseEntity.ok(ApiResponse.success("AI status",
                Map.of("activeProvider", aiProviderService.activeProvider(),
                       "strategy", "gemini → groq → openrouter (auto-fallback)")));
    }
}
