CREATE TABLE revoked_tokens (
  id UUID PRIMARY KEY,
  token_sha256 CHAR(64) NOT NULL UNIQUE,
  expires_at TIMESTAMPTZ NOT NULL,
  revoked_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT ck_revoked_tokens_hash CHECK (token_sha256 ~ '^[0-9a-f]{64}$')
);
CREATE INDEX idx_revoked_tokens_expiry ON revoked_tokens(expires_at);
