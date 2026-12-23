-- "Forgot password" links. Only a hash is stored, so a leaked database does not leak working links.
CREATE TABLE password_reset_tokens (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_password_reset_tokens_user ON password_reset_tokens(user_id);

-- Sign-ins older than this are refused. Set by a reset, so whoever knew the old password is signed out.
ALTER TABLE users ADD COLUMN sessions_valid_from TIMESTAMPTZ;
