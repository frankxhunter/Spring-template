package com.xtemplatex.services;

import com.xtemplatex.repositories.EmailVerificationTokenRepository;
import com.xtemplatex.repositories.PasswordResetTokenRepository;
import com.xtemplatex.repositories.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class TokenCleanupService {

    private static final Logger log = LoggerFactory.getLogger(TokenCleanupService.class);

    private final RefreshTokenRepository refreshTokenRepository;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;

    @Scheduled(cron = "${application.tokens.cleanup.cron}")
    @Transactional
    public void cleanupExpiredTokens() {
        LocalDateTime cutoff = LocalDateTime.now();
        int refreshTokens = refreshTokenRepository.deleteExpired(cutoff);
        int emailTokens = emailVerificationTokenRepository.deleteExpiredOrUsed(cutoff);
        int passwordResetTokens = passwordResetTokenRepository.deleteExpiredOrUsed(cutoff);

        if (refreshTokens + emailTokens + passwordResetTokens > 0) {
            log.info("Token cleanup removed {} refresh, {} email verification and {} password reset tokens",
                    refreshTokens, emailTokens, passwordResetTokens);
        }
    }
}
