package com.xtemplatex.repositories;

import com.xtemplatex.models.RefreshToken;
import com.xtemplatex.models.User;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RefreshTokenRepository extends CrudRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenId(String tokenId);

    List<RefreshToken> findAllByFamilyId(String familyId);

    void deleteAllByFamilyId(String familyId);

    void deleteByUser(User user);

    @Modifying
    @Query("delete from RefreshToken token where token.expiresAt < :cutoff")
    int deleteExpired(@Param("cutoff") LocalDateTime cutoff);
}
