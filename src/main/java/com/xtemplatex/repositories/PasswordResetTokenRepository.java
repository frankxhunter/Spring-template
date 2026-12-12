package com.xtemplatex.repositories;

import com.xtemplatex.models.PasswordResetToken;
import com.xtemplatex.models.User;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface PasswordResetTokenRepository extends CrudRepository<PasswordResetToken, Long> {

    Optional<PasswordResetToken> findByToken(String token);

    Optional<PasswordResetToken> findByUser(User user);

    void deleteByUser(User user);

    @Modifying
    @Query("delete from PasswordResetToken token where token.expiresAt < :cutoff or token.used = true or token.revoked = true")
    int deleteExpiredOrUsed(@Param("cutoff") LocalDateTime cutoff);
}
