-- Dev profile only (see application-dev.properties), because the password is public:
-- admin@booksaloon.test / Admin@123
INSERT INTO users (id, full_name, email, is_email_verified, password_hash, role_id, status, created_at, updated_at)
SELECT gen_random_uuid(), 'Dummy Admin', 'admin@booksaloon.test', TRUE,
       '$2a$10$shPJPNfNCLJEkyml36PP2eMPbH4rvaBGpDK7EiKawfkHJv1TFzrmS',
       (SELECT id FROM roles WHERE name = 'ADMIN'), 'ACTIVE', now(), now()
WHERE NOT EXISTS (SELECT 1 FROM users WHERE lower(email) = 'admin@booksaloon.test' AND status <> 'DELETED');
