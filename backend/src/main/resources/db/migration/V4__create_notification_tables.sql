CREATE TABLE notification_channel (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_role VARCHAR(20) NOT NULL,
    user_id BIGINT NOT NULL,
    channel VARCHAR(20) NOT NULL,
    address VARCHAR(100) NOT NULL,
    linked_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_notification_channel_role CHECK (user_role IN ('CUSTOMER', 'BARBER')),
    CONSTRAINT ck_notification_channel_channel CHECK (channel IN ('TELEGRAM')),
    CONSTRAINT uk_notification_channel_user UNIQUE (user_role, user_id, channel),
    CONSTRAINT uk_notification_channel_address UNIQUE (channel, address)
);

CREATE TABLE notification_link_token (
    token_hash VARCHAR(64) PRIMARY KEY,
    channel VARCHAR(20) NOT NULL,
    address VARCHAR(100) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_notification_link_token_channel CHECK (channel IN ('TELEGRAM')),
    CONSTRAINT ck_notification_link_token_expiry CHECK (expires_at > created_at)
);

CREATE INDEX ix_notification_link_token_expires ON notification_link_token (expires_at);

CREATE TABLE notification_outbox (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    appointment_id BIGINT,
    kind VARCHAR(40) NOT NULL,
    channel VARCHAR(20) NOT NULL,
    address VARCHAR(100) NOT NULL,
    message TEXT NOT NULL,
    status VARCHAR(20) NOT NULL,
    send_after TIMESTAMP WITH TIME ZONE NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    last_error VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    sent_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT fk_notification_outbox_appointment FOREIGN KEY (appointment_id) REFERENCES appointment (id),
    CONSTRAINT ck_notification_outbox_channel CHECK (channel IN ('TELEGRAM')),
    CONSTRAINT ck_notification_outbox_status CHECK (status IN ('PENDING', 'SENT', 'FAILED', 'DISCARDED')),
    CONSTRAINT ck_notification_outbox_attempts CHECK (attempts >= 0),
    CONSTRAINT ck_notification_outbox_sent_at CHECK ((status = 'SENT') = (sent_at IS NOT NULL))
);

CREATE INDEX ix_notification_outbox_pending ON notification_outbox (send_after) WHERE status = 'PENDING';
CREATE INDEX ix_notification_outbox_appointment ON notification_outbox (appointment_id);
