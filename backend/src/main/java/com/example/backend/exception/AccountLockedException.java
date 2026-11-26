package com.example.backend.exception;

import lombok.Getter;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

@Getter
public class AccountLockedException extends RuntimeException {

    private final LocalDateTime lockoutExpiration;
    private final Map<String, Object> details;

    public AccountLockedException(LocalDateTime lockoutExpiration) {
        super(buildMessage(lockoutExpiration));
        this.lockoutExpiration = lockoutExpiration;

        long remainingSeconds = 0;
        long remainingMinutes = 0;
        if (lockoutExpiration != null) {
            remainingSeconds = Math.max(0, Duration.between(LocalDateTime.now(), lockoutExpiration).getSeconds());
            remainingMinutes = (remainingSeconds + 59) / 60;
        }

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("errorCode", ErrorCode.ACCOUNT_LOCKED.name());
        map.put("locked", true);
        map.put("lockoutExpiration", lockoutExpiration != null ? lockoutExpiration.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) : null);
        map.put("remainingSeconds", remainingSeconds);
        map.put("remainingMinutes", remainingMinutes);
        this.details = map;
    }

    private static String buildMessage(LocalDateTime lockoutExpiration) {
        if (lockoutExpiration == null) {
            return "Account is temporarily locked due to 5 consecutive failed login attempts.";
        }
        long remainingSeconds = Math.max(0, Duration.between(LocalDateTime.now(), lockoutExpiration).getSeconds());
        long remainingMinutes = (remainingSeconds + 59) / 60;
        String formattedTime = lockoutExpiration.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        return String.format(
                "Account is temporarily locked for 15 minutes due to 5 consecutive failed login attempts. Unlock time: %s (approximately %d minute(s) remaining).",
                formattedTime, remainingMinutes
        );
    }
}
