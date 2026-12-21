CREATE TABLE IF NOT EXISTS booking (
    id uuid PRIMARY KEY,
    customer_id uuid NOT NULL,
    performance_id uuid NOT NULL,
    seat_codes text NOT NULL,
    amount_minor bigint NOT NULL CHECK (amount_minor > 0),
    currency char(3) NOT NULL,
    status text NOT NULL,
    hold_expires_at timestamptz,
    reason text
);
ALTER TABLE booking DROP CONSTRAINT IF EXISTS booking_status_check;
ALTER TABLE booking ADD CONSTRAINT booking_status_check CHECK (status IN (
    'PENDING_HOLD', 'PENDING_PAYMENT', 'HOLD_REJECTED', 'HOLD_EXPIRED',
    'CONFIRMING_SEATS', 'CONFIRMED', 'RELEASING_SEATS', 'PAYMENT_FAILED',
    'REFUND_PENDING', 'REFUNDED', 'REFUND_FAILED'));
CREATE TABLE IF NOT EXISTS booking_ticket (
    id uuid PRIMARY KEY,
    booking_id uuid NOT NULL REFERENCES booking(id),
    performance_id uuid NOT NULL,
    seat_code text NOT NULL,
    issued_at timestamptz NOT NULL,
    UNIQUE (booking_id, seat_code),
    UNIQUE (performance_id, seat_code)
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
CREATE TABLE IF NOT EXISTS payment_request_outbox (
    id uuid PRIMARY KEY,
    saga_id uuid NOT NULL,
    created_at timestamptz NOT NULL,
    processed_at timestamptz,
    payload jsonb NOT NULL,
    outbox_status text NOT NULL CHECK (outbox_status IN ('STARTED', 'COMPLETED', 'FAILED')),
    version integer NOT NULL
);
CREATE INDEX IF NOT EXISTS payment_request_outbox_status_created
    ON payment_request_outbox (outbox_status, created_at, id);
