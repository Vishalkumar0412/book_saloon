-- Dev profile only (see application-dev.properties), because the password is public:
-- admin@booksaloon.test / Admin@123
WITH new_admin AS (
    INSERT INTO users (id, full_name, email, is_email_verified, password_hash, status, created_at, updated_at)
    SELECT gen_random_uuid(), 'Dummy Admin', 'admin@booksaloon.test', TRUE,
           '$2a$10$shPJPNfNCLJEkyml36PP2eMPbH4rvaBGpDK7EiKawfkHJv1TFzrmS', 'ACTIVE', now(), now()
    WHERE NOT EXISTS (SELECT 1 FROM users WHERE lower(email) = 'admin@booksaloon.test' AND status <> 'DELETED')
    RETURNING id
)
INSERT INTO user_roles (id, user_id, role_id, status, created_at, updated_at)
SELECT gen_random_uuid(), new_admin.id, roles.id, 'ACTIVE', now(), now()
FROM new_admin, roles
WHERE roles.name = 'ADMIN';
