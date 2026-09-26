package com.xtemplatex.repositories;

import com.xtemplatex.models.RefreshToken;
import com.xtemplatex.models.User;
import org.springframework.data.repository.CrudRepository;

import java.util.Optional;

public interface RefreshTokenRepository extends CrudRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenId(String tokenId);

    void deleteByUser(User user);
}
