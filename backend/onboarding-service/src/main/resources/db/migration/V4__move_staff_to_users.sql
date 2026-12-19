-- Staff are users linked directly to the shop they work at
ALTER TABLE users ADD COLUMN shop_id UUID REFERENCES shops (id);

CREATE INDEX idx_users_shop_id ON users (shop_id);

UPDATE users
SET shop_id = (SELECT s.shop_id
               FROM shop_staff s
               WHERE s.user_id = users.id AND s.status <> 'DELETED'
               ORDER BY s.created_at DESC
               LIMIT 1);

DROP TABLE shop_staff;
