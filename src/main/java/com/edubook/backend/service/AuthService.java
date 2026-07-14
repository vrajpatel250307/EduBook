package com.edubook.backend.service;

import com.edubook.backend.dto.request.ForgotPasswordRequest;
import com.edubook.backend.dto.request.LoginRequest;
import com.edubook.backend.dto.request.RefreshTokenRequest;
import com.edubook.backend.dto.request.RegisterRequest;
import com.edubook.backend.dto.response.AuthResponse;
import com.edubook.backend.entity.User;
import com.edubook.backend.exception.EduBookException;
import com.edubook.backend.repository.UserRepository;
import com.edubook.backend.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final TokenStoreService tokenStore;

    private static final long OTP_EXPIRY_MS = 10 * 60 * 1000L; // 10 minutes
    private static final SecureRandom RANDOM = new SecureRandom();

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.getEmail().toLowerCase().trim();
        if (userRepository.existsByEmail(email)) {
            throw EduBookException.conflict("An account with this email already exists");
        }

        User user = new User();
        user.setEmail(email);
        user.setFullName(request.getName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user = userRepository.save(user);

        return issueTokens(user);
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail().toLowerCase().trim())
                .orElseThrow(() -> EduBookException.unauthorized("Invalid email or password"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw EduBookException.unauthorized("Invalid email or password");
        }

        if (!user.isActive()) {
            throw EduBookException.forbidden("Your account has been suspended. Please contact support.");
        }

        return issueTokens(user);
    }

    public Map<String, String> forgotPassword(ForgotPasswordRequest request) {
        // We always return success to avoid leaking whether an email is registered
        userRepository.findByEmail(request.getEmail().toLowerCase().trim()).ifPresent(user -> {
            String otp = String.format("%06d", RANDOM.nextInt(1_000_000));
            tokenStore.saveOtp(user.getEmail(), otp, OTP_EXPIRY_MS);
            // TODO: replace with real email delivery (e.g. SendGrid / SES)
            // emailService.sendOtp(user.getEmail(), otp);
        });

        // Return OTP in dev mode — remove the "otp" key before going to production
        String devOtp = tokenStore.verifyOtpDevPeek(request.getEmail().toLowerCase().trim());
        return devOtp != null
                ? Map.of("message", "OTP sent", "otp", devOtp)
                : Map.of("message", "If that email exists, an OTP has been sent");
    }

    public Map<String, String> refreshToken(RefreshTokenRequest request) {
        String token = request.getRefreshToken();

        if (!jwtUtil.validateToken(token)) {
            throw EduBookException.unauthorized("Invalid or expired refresh token");
        }

        if (!"refresh".equals(jwtUtil.extractTokenType(token))) {
            throw EduBookException.unauthorized("Not a refresh token");
        }

        String email = jwtUtil.extractUsername(token);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> EduBookException.unauthorized("User not found"));

        if (!tokenStore.isRefreshTokenValid(user.getId(), token)) {
            throw EduBookException.unauthorized("Refresh token has been revoked");
        }

        String newAccessToken = jwtUtil.generateToken(user.getEmail());
        return Map.of("accessToken", newAccessToken);
    }

    public void logout(Long userId) {
        tokenStore.invalidateRefreshToken(userId);
    }

    public void logoutByEmail(String email) {
        userRepository.findByEmail(email).ifPresent(user ->
                tokenStore.invalidateRefreshToken(user.getId()));
    }

    // --- helpers ---

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtUtil.generateToken(user.getEmail());
        String refreshToken = jwtUtil.generateRefreshToken(user.getEmail());
        tokenStore.saveRefreshToken(user.getId(), refreshToken);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .userId(user.getId())
                .name(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole())
                .subscriptionTier(user.getSubscriptionTier())
                .build();
    }
}
