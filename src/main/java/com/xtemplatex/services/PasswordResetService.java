package com.xtemplatex.services;

import com.xtemplatex.validators.SecurePasswordValidator;
import com.xtemplatex.models.PasswordResetToken;
import com.xtemplatex.models.User;
import com.xtemplatex.repositories.PasswordResetTokenRepository;
import com.xtemplatex.repositories.UserRepository;
import com.xtemplatex.util.EmailNormalizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;

@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_PASSWORD_LENGTH = 20;

    private final PasswordResetTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;
    private final String frontendBaseUrl;
    private final long expirationMinutes;

    public PasswordResetService(PasswordResetTokenRepository tokenRepository,
                                UserRepository userRepository,
                                EmailService emailService,
                                PasswordEncoder passwordEncoder,
                                RefreshTokenService refreshTokenService,
                                @Value("${application.frontend-base-url:http://localhost:4200}") String frontendBaseUrl,
                                @Value("${application.security.password-reset.expiration-minutes:30}") long expirationMinutes) {
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenService = refreshTokenService;
        this.frontendBaseUrl = frontendBaseUrl;
        this.expirationMinutes = expirationMinutes;
    }

    @Transactional
    public void requestReset(String email) {
        Optional<User> foundUser = userRepository.findByEmail(EmailNormalizer.normalize(email));
        if (foundUser.isEmpty()) {
            return;
        }

        User user = foundUser.get();
        tokenRepository.deleteByUser(user);

        PasswordResetToken token = new PasswordResetToken();
        token.setToken(generateRandomToken());
        token.setUser(user);
        token.setExpiresAt(LocalDateTime.now().plusMinutes(expirationMinutes));
        token.setUsed(false);
        token.setRevoked(false);
        tokenRepository.save(token);

        emailService.sendPasswordResetEmail(user, token.getToken(), frontendBaseUrl.trim());
    }

    @Transactional
    public void resetPassword(String tokenValue, String newPassword) {
        PasswordResetToken token = tokenRepository.findByToken(tokenValue)
                .orElseThrow(() -> new IllegalArgumentException("Invalid or expired password reset token"));

        if (token.isUsed() || token.isRevoked() || token.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Invalid or expired password reset token");
        }

        if (newPassword == null
                || newPassword.length() < MIN_PASSWORD_LENGTH
                || newPassword.length() > MAX_PASSWORD_LENGTH
                || !new SecurePasswordValidator().isValid(newPassword, null)) {
            throw new IllegalArgumentException("Password does not meet the security requirements");
        }

        User user = token.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        token.setUsed(true);
        tokenRepository.save(token);

        refreshTokenService.deleteTokensForUser(user);
    }

    private String generateRandomToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
