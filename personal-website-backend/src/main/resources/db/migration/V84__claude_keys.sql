-- Keys that let Claude do tasks on the site (/api/mcp). Only a hash is kept, so nobody can read a key from here.
CREATE TABLE claude_keys (
    id           UUID PRIMARY KEY,
    name         VARCHAR(60) NOT NULL,
    key_hash     VARCHAR(64) NOT NULL UNIQUE,
    can_change   BOOLEAN     NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    ends_at      TIMESTAMPTZ NOT NULL,
    last_used_at TIMESTAMPTZ,
    revoked_at   TIMESTAMPTZ
);
