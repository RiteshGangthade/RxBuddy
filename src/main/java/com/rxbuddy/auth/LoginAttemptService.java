package com.rxbuddy.auth;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class LoginAttemptService {

    private final LoginAttemptRepository loginAttemptRepository;

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCKOUT_MINUTES = 30;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailedAttempt(String phone, String ipAddress) {
        try {
            loginAttemptRepository.save(LoginAttempt.builder()
                    .phone(phone)
                    .success(false)
                    .ipAddress(ipAddress)
                    .build());
        } catch (Exception e) {
            log.warn("Failed to record login attempt for rate limiting", e);
        }
    }

    @Transactional(readOnly = true)
    public boolean isAccountLocked(String phone) {
        long recentFailures = loginAttemptRepository.countFailedAttemptsSince(
                phone, LocalDateTime.now().minusMinutes(LOCKOUT_MINUTES));
        return recentFailures >= MAX_FAILED_ATTEMPTS;
    }
}
