-- Someone who signs up with a mobile number has no name or email yet
ALTER TABLE users ALTER COLUMN full_name DROP NOT NULL;
ALTER TABLE users ALTER COLUMN email DROP NOT NULL;

-- One account per verified number. Unverified numbers may repeat, so nobody can block someone else's number.
CREATE UNIQUE INDEX uq_users_verified_mobile ON users (mobile_number) WHERE is_mobile_verified AND status <> 'DELETED';

CREATE TABLE otp_codes (
    id            UUID PRIMARY KEY,
    mobile_number VARCHAR(20)  NOT NULL,
    code_hash     VARCHAR(100) NOT NULL,
    attempts      INTEGER      NOT NULL DEFAULT 0,
    expires_at    TIMESTAMPTZ  NOT NULL,
    used_at       TIMESTAMPTZ,
    created_at    TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_otp_codes_mobile ON otp_codes (mobile_number, created_at DESC);

CREATE TABLE refresh_tokens (
    id         UUID PRIMARY KEY,
    user_id    UUID         NOT NULL REFERENCES users (id),
    token_hash VARCHAR(100) NOT NULL,
    expires_at TIMESTAMPTZ  NOT NULL,
    revoked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens (user_id);
