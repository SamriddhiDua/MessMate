package com.messmate.auth.service;

import com.messmate.auth.entity.RevokedToken;
import com.messmate.auth.repository.RevokedTokenRepository;
import com.messmate.auth.security.JwtService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TokenRevocationService {
    private final RevokedTokenRepository tokens;
    private final JwtService jwt;
    public TokenRevocationService(RevokedTokenRepository tokens, JwtService jwt) { this.tokens = tokens; this.jwt = jwt; }
    public boolean isRevoked(String token) { return tokens.existsByTokenSha256(hash(token)); }
    @Transactional public void revokeIfValid(String token) {
        Instant expiry = jwt.expiresAt(token);
        if (expiry == null || !expiry.isAfter(Instant.now())) return;
        String hash = hash(token);
        if (!tokens.existsByTokenSha256(hash)) tokens.save(new RevokedToken(hash, expiry));
    }
    private String hash(String token) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException impossible) { throw new IllegalStateException("SHA-256 is unavailable", impossible); }
    }
}
