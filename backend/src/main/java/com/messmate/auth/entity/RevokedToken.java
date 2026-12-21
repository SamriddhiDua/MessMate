package com.messmate.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "revoked_tokens")
public class RevokedToken {
    @Id private UUID id;
    @Column(name = "token_sha256", nullable = false, unique = true, length = 64) private String tokenSha256;
    @Column(name = "expires_at", nullable = false) private Instant expiresAt;
    @Column(name = "revoked_at", nullable = false) private Instant revokedAt;
    protected RevokedToken() {}
    public RevokedToken(String hash, Instant expiry) { id = UUID.randomUUID(); tokenSha256 = hash; expiresAt = expiry; revokedAt = Instant.now(); }
    public String getTokenSha256() { return tokenSha256; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getRevokedAt() { return revokedAt; }
}
