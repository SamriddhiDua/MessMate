package com.messmate.auth.repository;

import com.messmate.auth.entity.RevokedToken;
import java.time.Instant;
import java.util.UUID;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RevokedTokenRepository extends JpaRepository<RevokedToken, UUID> {
    boolean existsByTokenSha256(String tokenSha256);
    Optional<RevokedToken> findByTokenSha256(String tokenSha256);
    long deleteByExpiresAtBefore(Instant cutoff);
}
