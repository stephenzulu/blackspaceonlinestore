package com.example.blackspace.Config;

import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LoginAttemptService {

    private static final int MAX_ATTEMPTS = 5;
    private static final int BLOCK_MINUTES = 15;

    private final ConcurrentHashMap<String, AttemptInfo> attempts = new ConcurrentHashMap<>();

    public void registerFailedAttempt(String ip) {
        attempts.compute(ip, (key, info) -> {
            if (info == null || info.blockedUntil != null && LocalDateTime.now().isAfter(info.blockedUntil)) {
                return new AttemptInfo(1, null);
            }
            int newCount = info.count + 1;
            LocalDateTime blocked = newCount >= MAX_ATTEMPTS ? LocalDateTime.now().plusMinutes(BLOCK_MINUTES) : null;
            return new AttemptInfo(newCount, blocked);
        });
    }

    public boolean isBlocked(String ip) {
        AttemptInfo info = attempts.get(ip);
        if (info == null) return false;
        if (info.blockedUntil == null) return false;
        if (LocalDateTime.now().isAfter(info.blockedUntil)) {
            attempts.remove(ip);
            return false;
        }
        return true;
    }

    public void resetAttempts(String ip) {
        attempts.remove(ip);
    }

    public int getAttemptCount(String ip) {
        AttemptInfo info = attempts.get(ip);
        return info != null ? info.count : 0;
    }

    public LocalDateTime getBlockedUntil(String ip) {
        AttemptInfo info = attempts.get(ip);
        return info != null ? info.blockedUntil : null;
    }

    private static class AttemptInfo {
        final int count;
        final LocalDateTime blockedUntil;

        AttemptInfo(int count, LocalDateTime blockedUntil) {
            this.count = count;
            this.blockedUntil = blockedUntil;
        }
    }
}
