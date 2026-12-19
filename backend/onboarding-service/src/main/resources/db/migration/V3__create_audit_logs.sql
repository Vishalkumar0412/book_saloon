CREATE TABLE audit_logs (
    id          UUID PRIMARY KEY,
    actor       VARCHAR(255) NOT NULL,
    action      VARCHAR(20)  NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    entity_id   UUID         NOT NULL,
    changes     JSONB,
    created_at  TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_audit_logs_entity ON audit_logs (entity_type, entity_id, created_at);
CREATE INDEX idx_audit_logs_actor ON audit_logs (actor, created_at);
