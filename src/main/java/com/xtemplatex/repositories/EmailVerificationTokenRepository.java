package com.xtemplatex.repositories;

import com.xtemplatex.models.EmailVerificationToken;
import com.xtemplatex.models.User;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface EmailVerificationTokenRepository extends CrudRepository<EmailVerificationToken, Long> {

    Optional<EmailVerificationToken> findByToken(String token);

    Optional<EmailVerificationToken> findByUser(User user);

    void deleteByUser(User user);

    @Modifying
    @Query("delete from EmailVerificationToken token where token.expiresAt < :cutoff or token.used = true")
    int deleteExpiredOrUsed(@Param("cutoff") LocalDateTime cutoff);
}

