CREATE TABLE IF NOT EXISTS booking (
    id uuid PRIMARY KEY,
    customer_id uuid NOT NULL,
    performance_id uuid NOT NULL,
    seat_codes text NOT NULL,
    amount_minor bigint NOT NULL CHECK (amount_minor > 0),
    currency char(3) NOT NULL,
    status text NOT NULL CHECK (status IN ('PENDING_HOLD', 'PENDING_PAYMENT', 'HOLD_REJECTED', 'HOLD_EXPIRED')),
    hold_expires_at timestamptz,
    reason text
);
CREATE TABLE IF NOT EXISTS seat_hold_request_outbox (
    id uuid PRIMARY KEY,
    saga_id uuid NOT NULL,
    created_at timestamptz NOT NULL,
    processed_at timestamptz,
    payload jsonb NOT NULL,
    outbox_status text NOT NULL CHECK (outbox_status IN ('STARTED', 'COMPLETED', 'FAILED')),
    version integer NOT NULL
);
CREATE INDEX IF NOT EXISTS seat_hold_request_outbox_status_created
    ON seat_hold_request_outbox (outbox_status, created_at, id);
