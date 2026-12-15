CREATE TABLE IF NOT EXISTS ticket_event (
    id uuid PRIMARY KEY,
    title text NOT NULL
);
CREATE TABLE IF NOT EXISTS performance (
    id uuid PRIMARY KEY,
    event_id uuid NOT NULL REFERENCES ticket_event(id),
    starts_at timestamptz NOT NULL,
    currency char(3) NOT NULL
);
CREATE TABLE IF NOT EXISTS seat_hold (
    booking_id uuid PRIMARY KEY,
    performance_id uuid NOT NULL REFERENCES performance(id),
    seat_codes text NOT NULL,
    amount_minor bigint NOT NULL DEFAULT 0,
    expires_at timestamptz NOT NULL,
    state text NOT NULL CHECK (state IN ('ACTIVE', 'REJECTED', 'EXPIRED', 'RELEASED', 'CONFIRMED')),
    reason text
);
CREATE INDEX IF NOT EXISTS seat_hold_active_expiry ON seat_hold (expires_at) WHERE state = 'ACTIVE';
CREATE TABLE IF NOT EXISTS performance_seat (
    performance_id uuid NOT NULL REFERENCES performance(id),
    code text NOT NULL,
    price_minor bigint NOT NULL CHECK (price_minor > 0),
    state text NOT NULL DEFAULT 'AVAILABLE' CHECK (state IN ('AVAILABLE', 'HELD', 'BOOKED')),
    booking_id uuid REFERENCES seat_hold(booking_id),
    PRIMARY KEY (performance_id, code),
    CHECK ((state = 'AVAILABLE') = (booking_id IS NULL))
);
CREATE TABLE IF NOT EXISTS processed_seat_command (message_id uuid PRIMARY KEY);
CREATE TABLE IF NOT EXISTS seat_hold_response_outbox (
    id uuid PRIMARY KEY,
    saga_id uuid NOT NULL,
    created_at timestamptz NOT NULL,
    processed_at timestamptz,
    payload jsonb NOT NULL,
    outbox_status text NOT NULL CHECK (outbox_status IN ('STARTED', 'COMPLETED', 'FAILED')),
    version integer NOT NULL
);
CREATE INDEX IF NOT EXISTS seat_hold_response_outbox_status_created
    ON seat_hold_response_outbox (outbox_status, created_at, id);

CREATE MATERIALIZED VIEW IF NOT EXISTS performance_catalog_m_view AS
SELECT p.id AS performance_id,
       e.id AS event_id,
       e.title AS event_title,
       p.starts_at,
       p.currency,
       s.code AS seat_code,
       s.price_minor AS seat_price_minor
FROM performance p
JOIN ticket_event e ON e.id = p.event_id
LEFT JOIN performance_seat s ON s.performance_id = p.id
WITH DATA;

CREATE UNIQUE INDEX IF NOT EXISTS performance_catalog_m_view_performance_seat
    ON performance_catalog_m_view (performance_id, seat_code);

CREATE OR REPLACE FUNCTION refresh_performance_catalog_m_view()
RETURNS trigger AS '
BEGIN
    REFRESH MATERIALIZED VIEW performance_catalog_m_view;
    RETURN NULL;
END;
' LANGUAGE plpgsql;

CREATE OR REPLACE TRIGGER refresh_performance_catalog_on_event_title_change
    AFTER UPDATE OF title ON ticket_event
    FOR EACH STATEMENT EXECUTE FUNCTION refresh_performance_catalog_m_view();

CREATE OR REPLACE TRIGGER refresh_performance_catalog_on_performance_change
    AFTER INSERT OR UPDATE OR DELETE OR TRUNCATE ON performance
    FOR EACH STATEMENT EXECUTE FUNCTION refresh_performance_catalog_m_view();

CREATE OR REPLACE TRIGGER refresh_performance_catalog_on_seat_catalog_change
    AFTER INSERT OR DELETE OR TRUNCATE OR UPDATE OF performance_id, code, price_minor ON performance_seat
    FOR EACH STATEMENT EXECUTE FUNCTION refresh_performance_catalog_m_view();
