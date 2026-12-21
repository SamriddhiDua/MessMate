package com.messmate.auth.service;

import com.messmate.auth.repository.RevokedTokenRepository;
import java.time.Instant;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(prefix = "app.security.revocation-cleanup", name = "enabled", havingValue = "true", matchIfMissing = true)
public class TokenRevocationCleanup {
    private final RevokedTokenRepository tokens;
    public TokenRevocationCleanup(RevokedTokenRepository tokens) { this.tokens = tokens; }
    @Scheduled(fixedDelayString = "PT6H")
    @Transactional
    public void removeExpired() { tokens.deleteByExpiresAtBefore(Instant.now()); }
}
