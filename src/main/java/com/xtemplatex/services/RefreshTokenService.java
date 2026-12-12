package com.xtemplatex.services;

import com.xtemplatex.configuration.JwtService;
import com.xtemplatex.models.RefreshToken;
import com.xtemplatex.models.User;
import com.xtemplatex.repositories.RefreshTokenRepository;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private static final Logger log = LoggerFactory.getLogger(RefreshTokenService.class);

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository, JwtService jwtService) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtService = jwtService;
    }

    @Transactional
    public String createRefreshToken(User user) {
        return createRefreshToken(user, UUID.randomUUID().toString());
    }

    @Transactional
    public String createRefreshToken(User user, String familyId) {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setTokenId(UUID.randomUUID().toString());
        refreshToken.setUser(user);
        refreshToken.setFamilyId(familyId);
        refreshToken.setExpiresAt(LocalDateTime.now().plus(Duration.ofMillis(jwtService.getRefreshExpirationMs())));
        refreshToken.setRevoked(false);

        refreshTokenRepository.save(refreshToken);
        return jwtService.generateRefreshToken(user.getEmail(), refreshToken.getTokenId());
    }

    @Transactional
    public void revokeRefreshToken(String refreshTokenValue) {
        String tokenId = jwtService.extractTokenId(refreshTokenValue);
        RefreshToken refreshToken = refreshTokenRepository.findByTokenId(tokenId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid refresh token"));
        refreshToken.setRevoked(true);
        refreshTokenRepository.save(refreshToken);
    }

    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public String rotateRefreshToken(String refreshTokenValue, User user) {
        RefreshToken currentToken = getValidRefreshToken(refreshTokenValue, user);
        String familyId = resolveFamilyId(currentToken);
        currentToken.setRevoked(true);
        refreshTokenRepository.save(currentToken);

        return createRefreshToken(user, familyId);
    }

    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public RefreshToken getValidRefreshToken(String refreshTokenValue, User user) {
        String tokenId = jwtService.extractTokenId(refreshTokenValue);
        RefreshToken refreshToken = refreshTokenRepository.findByTokenId(tokenId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid refresh token"));

        if (refreshToken.isRevoked()) {
            revokeTokenFamily(refreshToken);
            throw new IllegalArgumentException("Invalid refresh token");
        }

        if (refreshToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Invalid refresh token");
        }

        if (!refreshToken.getUser().getEmail().equals(user.getEmail())) {
            throw new IllegalArgumentException("Invalid refresh token");
        }

        return refreshToken;
    }

    private String resolveFamilyId(RefreshToken refreshToken) {
        if (refreshToken.getFamilyId() == null || refreshToken.getFamilyId().isBlank()) {
            refreshToken.setFamilyId(UUID.randomUUID().toString());
        }
        return refreshToken.getFamilyId();
    }

    private void revokeTokenFamily(RefreshToken refreshToken) {
        String familyId = resolveFamilyId(refreshToken);
        refreshTokenRepository.save(refreshToken);
        log.warn("Refresh token reuse detected for user {} (family {}). Revoking the entire token family; possible token theft.",
                refreshToken.getUser().getEmail(), familyId);
        refreshTokenRepository.deleteAllByFamilyId(familyId);
    }

    @Transactional
    public void deleteTokensForUser(User user) {
        refreshTokenRepository.deleteByUser(user);
    }
}
