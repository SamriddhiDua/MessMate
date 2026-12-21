ALTER TABLE revoked_tokens
    ALTER COLUMN token_sha256 TYPE VARCHAR(64)
    USING btrim(token_sha256)::VARCHAR(64);
