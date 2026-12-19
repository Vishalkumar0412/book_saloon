-- A user can have several roles, e.g. a shop owner who is also a customer.
CREATE TABLE user_roles (
    id         UUID PRIMARY KEY,
    user_id    UUID        NOT NULL REFERENCES users (id),
    role_id    UUID        NOT NULL REFERENCES roles (id),
    status     VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted_at TIMESTAMPTZ
);

CREATE UNIQUE INDEX uq_user_roles ON user_roles (user_id, role_id) WHERE status <> 'DELETED';
CREATE INDEX idx_user_roles_role_id ON user_roles (role_id);

INSERT INTO user_roles (id, user_id, role_id, status, created_at, updated_at)
SELECT gen_random_uuid(), id, role_id, 'ACTIVE', created_at, now()
FROM users;

ALTER TABLE users DROP COLUMN role_id;
