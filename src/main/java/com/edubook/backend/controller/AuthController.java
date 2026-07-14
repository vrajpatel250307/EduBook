package com.edubook.backend.controller;

import com.edubook.backend.dto.request.ForgotPasswordRequest;
import com.edubook.backend.dto.request.LoginRequest;
import com.edubook.backend.dto.request.RefreshTokenRequest;
import com.edubook.backend.dto.request.RegisterRequest;
import com.edubook.backend.dto.response.ApiResponse;
import com.edubook.backend.dto.response.AuthResponse;
import com.edubook.backend.exception.EduBookException;
import com.edubook.backend.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse data = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Registration successful", data));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse data = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success("Login successful", data));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<Map<String, String>>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {
        Map<String, String> result = authService.forgotPassword(request);
        return ResponseEntity.ok(ApiResponse.success("OTP request processed", result));
    }

    @PostMapping("/refresh-token")
    public ResponseEntity<ApiResponse<Map<String, String>>> refreshToken(
            @Valid @RequestBody RefreshTokenRequest request) {
        Map<String, String> result = authService.refreshToken(request);
        return ResponseEntity.ok(ApiResponse.success("Token refreshed", result));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(@AuthenticationPrincipal UserDetails userDetails) {
        if (userDetails == null) {
            throw EduBookException.unauthorized("Not authenticated");
        }
        // userId is resolved by looking up the authenticated user's email
        // The JwtFilter already validated the token so userDetails is guaranteed here
        authService.logoutByEmail(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Logged out successfully"));
    }
}
