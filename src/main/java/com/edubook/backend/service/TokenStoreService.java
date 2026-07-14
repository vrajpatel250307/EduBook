package com.edubook.backend.service;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * In-memory store for refresh tokens, OTPs, and token blacklist.
 * Replace with Redis for production multi-instance deployments.
 */
@Service
public class TokenStoreService {

    // userId → refreshToken
    private final Map<Long, String> refreshTokens = new ConcurrentHashMap<>();

    // blacklisted refresh tokens (logged-out)
    private final Map<String, Long> blacklist = new ConcurrentHashMap<>();

    // email → OTP entry
    private final Map<String, OtpEntry> otpStore = new ConcurrentHashMap<>();

    private final ScheduledExecutorService cleaner = Executors.newSingleThreadScheduledExecutor();

    public TokenStoreService() {
        // Purge expired OTPs every 5 minutes
        cleaner.scheduleAtFixedRate(this::purgeExpiredOtps, 5, 5, TimeUnit.MINUTES);
    }

    // --- Refresh tokens ---

    public void saveRefreshToken(Long userId, String token) {
        refreshTokens.put(userId, token);
    }

    public boolean isRefreshTokenValid(Long userId, String token) {
        String stored = refreshTokens.get(userId);
        return stored != null && stored.equals(token) && !blacklist.containsKey(token);
    }

    public void invalidateRefreshToken(Long userId) {
        String token = refreshTokens.remove(userId);
        if (token != null) {
            blacklist.put(token, System.currentTimeMillis());
        }
    }

    public boolean isBlacklisted(String token) {
        return blacklist.containsKey(token);
    }

    // --- OTP ---

    public void saveOtp(String email, String otp, long expiryMs) {
        otpStore.put(email, new OtpEntry(otp, System.currentTimeMillis() + expiryMs));
    }

    /** Dev-only: peek at the stored OTP without consuming it. Remove before production. */
    public String verifyOtpDevPeek(String email) {
        OtpEntry entry = otpStore.get(email);
        if (entry == null || System.currentTimeMillis() > entry.expiresAt()) return null;
        return entry.otp();
    }

    public boolean verifyOtp(String email, String otp) {
        OtpEntry entry = otpStore.get(email);
        if (entry == null || System.currentTimeMillis() > entry.expiresAt()) return false;
        boolean valid = entry.otp().equals(otp);
        if (valid) otpStore.remove(email);
        return valid;
    }

    private void purgeExpiredOtps() {
        long now = System.currentTimeMillis();
        otpStore.entrySet().removeIf(e -> now > e.getValue().expiresAt());
        // Also purge old blacklist entries (keep last 24h)
        blacklist.entrySet().removeIf(e -> now - e.getValue() > 86_400_000L);
    }

    private record OtpEntry(String otp, long expiresAt) {}
}
