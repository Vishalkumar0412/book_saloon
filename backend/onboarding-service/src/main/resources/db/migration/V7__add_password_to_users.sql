-- Only admins log in with a password. Holds a BCrypt hash, never the password itself.
ALTER TABLE users ADD COLUMN password_hash VARCHAR(100);
