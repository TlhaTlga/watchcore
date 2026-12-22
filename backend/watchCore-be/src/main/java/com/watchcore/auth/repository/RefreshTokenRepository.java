package com.watchcore.auth.repository;

import com.watchcore.auth.entity.RefreshToken;
import com.watchcore.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    Optional<RefreshToken> findByTokenAndRevokedFalse(String token);

    void deleteAllByUser(User user);
}
