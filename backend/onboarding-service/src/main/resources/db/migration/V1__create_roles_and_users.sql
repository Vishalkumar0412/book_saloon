CREATE TABLE roles (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name       VARCHAR(30) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO roles (name) VALUES ('ADMIN'), ('SHOP_OWNER'), ('STAFF'), ('CUSTOMER');

CREATE TABLE users (
    id                 UUID PRIMARY KEY,
    google_id          VARCHAR(255),
    full_name          VARCHAR(150) NOT NULL,
    role_id            UUID         NOT NULL REFERENCES roles (id),
    email              VARCHAR(255) NOT NULL,
    is_email_verified  BOOLEAN      NOT NULL DEFAULT FALSE,
    mobile_number      VARCHAR(20),
    is_mobile_verified BOOLEAN      NOT NULL DEFAULT FALSE,
    status             VARCHAR(20)  NOT NULL,
    created_at         TIMESTAMPTZ  NOT NULL,
    updated_at         TIMESTAMPTZ  NOT NULL,
    deleted_at         TIMESTAMPTZ
);

-- Deleted users keep their row, so uniqueness applies only to the rest. This lets someone sign up again.
CREATE UNIQUE INDEX uq_users_google_id ON users (google_id) WHERE status <> 'DELETED';
CREATE UNIQUE INDEX uq_users_email ON users (lower(email)) WHERE status <> 'DELETED';
CREATE INDEX idx_users_role_id ON users (role_id);
