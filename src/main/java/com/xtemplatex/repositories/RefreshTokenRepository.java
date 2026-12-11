package com.xtemplatex.repositories;

import com.xtemplatex.models.RefreshToken;
import com.xtemplatex.models.User;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

public interface RefreshTokenRepository extends CrudRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenId(String tokenId);

    List<RefreshToken> findAllByFamilyId(String familyId);

    void deleteAllByFamilyId(String familyId);

    void deleteByUser(User user);
}
