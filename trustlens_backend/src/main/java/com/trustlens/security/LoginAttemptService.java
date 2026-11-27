package com.trustlens.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LoginAttemptService {

    @Value("${trustlens.security.rate-limit.max-login-attempts:5}")
    private int maxAttempts;

    @Value("${trustlens.security.rate-limit.lockout-minutes:15}")
    private int lockoutMinutes;

    private final Map<String, AttemptTracker> attemptsMap = new ConcurrentHashMap<>();

    public void loginSucceeded(String key) {
        attemptsMap.remove(key.toLowerCase());
    }

    public void loginFailed(String key) {
        String normalizedKey = key.toLowerCase();
        attemptsMap.compute(normalizedKey, (k, existing) -> {
            Instant now = Instant.now();
            if (existing == null || existing.isExpired(lockoutMinutes)) {
                return new AttemptTracker(1, now);
            }
            return new AttemptTracker(existing.attempts + 1, now);
        });
    }

    public boolean isBlocked(String key) {
        String normalizedKey = key.toLowerCase();
        AttemptTracker tracker = attemptsMap.get(normalizedKey);
        if (tracker == null) {
            return false;
        }
        if (tracker.isExpired(lockoutMinutes)) {
            attemptsMap.remove(normalizedKey);
            return false;
        }
        return tracker.attempts >= maxAttempts;
    }

    public Instant getLockoutUntil(String key) {
        String normalizedKey = key.toLowerCase();
        AttemptTracker tracker = attemptsMap.get(normalizedKey);
        if (tracker != null && tracker.attempts >= maxAttempts) {
            return tracker.lastAttempt.plus(lockoutMinutes, ChronoUnit.MINUTES);
        }
        return null;
    }

    private record AttemptTracker(int attempts, Instant lastAttempt) {
        boolean isExpired(int lockoutMins) {
            return Instant.now().isAfter(lastAttempt.plus(lockoutMins, ChronoUnit.MINUTES));
        }
    }
}
