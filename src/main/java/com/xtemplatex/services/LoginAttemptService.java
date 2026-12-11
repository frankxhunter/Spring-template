package com.xtemplatex.services;

import com.xtemplatex.models.User;
import com.xtemplatex.repositories.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Service
public class LoginAttemptService {

    private static final Logger log = LoggerFactory.getLogger(LoginAttemptService.class);

    private final UserRepository userRepository;
    private final int maxAttempts;
    private final long lockoutDurationMinutes;

    public LoginAttemptService(UserRepository userRepository,
                               @Value("${application.security.lockout.max-attempts:5}") int maxAttempts,
                               @Value("${application.security.lockout.duration-minutes:15}") long lockoutDurationMinutes) {
        this.userRepository = userRepository;
        this.maxAttempts = maxAttempts;
        this.lockoutDurationMinutes = lockoutDurationMinutes;
    }

    public boolean isLocked(User user) {
        Instant lockoutUntil = user.getLockoutUntil();
        return lockoutUntil != null && lockoutUntil.isAfter(Instant.now());
    }

    public void assertNotLocked(User user) {
        if (isLocked(user)) {
            log.warn("Login blocked for locked account");
            throw new com.xtemplatex.exceptions.AccountLockedException(
                    "Account temporarily locked due to failed login attempts. Try again later.");
        }
    }

    public void recordFailure(User user) {
        int attempts = user.getFailedLoginAttempts() + 1;
        user.setFailedLoginAttempts(attempts);
        if (attempts >= maxAttempts) {
            user.setLockoutUntil(Instant.now().plus(Duration.ofMinutes(lockoutDurationMinutes)));
            user.setFailedLoginAttempts(0);
            log.warn("Account locked after repeated failed login attempts");
        }
        userRepository.save(user);
    }

    public void reset(User user) {
        if (user.getFailedLoginAttempts() != 0 || user.getLockoutUntil() != null) {
            user.setFailedLoginAttempts(0);
            user.setLockoutUntil(null);
            userRepository.save(user);
        }
    }

    public void clearExpiredLock(User user) {
        Instant lockoutUntil = user.getLockoutUntil();
        if (lockoutUntil != null && !lockoutUntil.isAfter(Instant.now())) {
            user.setFailedLoginAttempts(0);
            user.setLockoutUntil(null);
            userRepository.save(user);
        }
    }
}
