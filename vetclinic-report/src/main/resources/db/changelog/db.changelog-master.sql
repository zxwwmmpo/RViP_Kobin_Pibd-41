--liquibase formatted sql

--changeset vetclinic-report:001-create-outbox
CREATE TABLE outbox_message (
    report_id       UUID PRIMARY KEY,
    payload         BYTEA NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sent_at         TIMESTAMPTZ
);

CREATE INDEX outbox_message_pending_idx
    ON outbox_message (next_attempt_at, report_id)
    WHERE sent_at IS NULL;