CREATE TABLE addresses (
    id          UUID PRIMARY KEY,
    line1       VARCHAR(255) NOT NULL,
    line2       VARCHAR(255),
    city        VARCHAR(100) NOT NULL,
    state       VARCHAR(100) NOT NULL,
    postal_code VARCHAR(20)  NOT NULL,
    country     VARCHAR(100) NOT NULL,
    latitude    NUMERIC(9, 6),
    longitude   NUMERIC(9, 6),
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL
);

CREATE TABLE shops (
    id             UUID PRIMARY KEY,
    name           VARCHAR(150) NOT NULL,
    description    TEXT,
    email          VARCHAR(255),
    contact_number VARCHAR(20)  NOT NULL,
    category       VARCHAR(30)  NOT NULL,
    shop_type      VARCHAR(20)  NOT NULL,
    status         VARCHAR(20)  NOT NULL,
    owner_id       UUID         NOT NULL REFERENCES users (id),
    address_id     UUID         NOT NULL UNIQUE REFERENCES addresses (id),
    parent_shop_id UUID REFERENCES shops (id),
    created_at     TIMESTAMPTZ  NOT NULL,
    updated_at     TIMESTAMPTZ  NOT NULL,
    deleted_at     TIMESTAMPTZ,
    CONSTRAINT ck_shops_not_own_branch CHECK (parent_shop_id <> id)
);

CREATE INDEX idx_shops_owner_id ON shops (owner_id);
CREATE INDEX idx_shops_parent_shop_id ON shops (parent_shop_id);

CREATE TABLE shop_timings (
    id          UUID PRIMARY KEY,
    shop_id     UUID        NOT NULL REFERENCES shops (id),
    day_of_week VARCHAR(10) NOT NULL,
    opens_at    TIME,
    closes_at   TIME,
    is_closed   BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ NOT NULL,
    updated_at  TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_shop_timings_shop_day UNIQUE (shop_id, day_of_week),
    CONSTRAINT ck_shop_timings_hours CHECK (is_closed OR (opens_at IS NOT NULL AND closes_at IS NOT NULL))
);

CREATE TABLE shop_staff (
    id         UUID PRIMARY KEY,
    shop_id    UUID        NOT NULL REFERENCES shops (id),
    user_id    UUID        NOT NULL REFERENCES users (id),
    status     VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted_at TIMESTAMPTZ
);

-- Someone who left a shop can be added to it again
CREATE UNIQUE INDEX uq_shop_staff_shop_user ON shop_staff (shop_id, user_id) WHERE status <> 'DELETED';
CREATE INDEX idx_shop_staff_user_id ON shop_staff (user_id);

CREATE TABLE shop_images (
    id            UUID PRIMARY KEY,
    shop_id       UUID          NOT NULL REFERENCES shops (id),
    image_url     VARCHAR(1000) NOT NULL,
    display_order INTEGER       NOT NULL DEFAULT 0,
    status        VARCHAR(20)   NOT NULL,
    created_at    TIMESTAMPTZ   NOT NULL,
    updated_at    TIMESTAMPTZ   NOT NULL,
    deleted_at    TIMESTAMPTZ
);

CREATE INDEX idx_shop_images_shop_id ON shop_images (shop_id);

CREATE TABLE shop_services (
    id               UUID PRIMARY KEY,
    shop_id          UUID           NOT NULL REFERENCES shops (id),
    name             VARCHAR(150)   NOT NULL,
    description      TEXT,
    price            NUMERIC(10, 2) NOT NULL CHECK (price >= 0),
    duration_minutes INTEGER        NOT NULL CHECK (duration_minutes > 0),
    status           VARCHAR(20)    NOT NULL,
    created_at       TIMESTAMPTZ    NOT NULL,
    updated_at       TIMESTAMPTZ    NOT NULL,
    deleted_at       TIMESTAMPTZ
);

CREATE INDEX idx_shop_services_shop_id ON shop_services (shop_id);
