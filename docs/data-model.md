# PostgreSQL data model

Booking and Seat Inventory have separate databases. References between them use IDs. Foreign keys apply within each database.

## Booking

```mermaid
erDiagram
    BOOKING {
        uuid id PK
        uuid customer_id
        uuid performance_id
        text seat_codes
        bigint amount_minor
        string currency
        text status
        timestamptz hold_expires_at
        text reason
    }
    SEAT_HOLD_REQUEST_OUTBOX {
        uuid id PK
        uuid saga_id
        timestamptz created_at
        timestamptz processed_at
        jsonb payload
        text outbox_status
        int version
    }
```

The booking UUID also serves as the idempotency key and outbox correlation ID.

## Seat Inventory

```mermaid
erDiagram
    TICKET_EVENT ||--o{ PERFORMANCE : schedules
    PERFORMANCE ||--o{ PERFORMANCE_SEAT : contains
    PERFORMANCE ||--o{ SEAT_HOLD : owns
    SEAT_HOLD o|--o{ PERFORMANCE_SEAT : allocates

    TICKET_EVENT {
        uuid id PK
        text title
    }
    PERFORMANCE {
        uuid id PK
        uuid event_id FK
        timestamptz starts_at
        string currency
    }
    PERFORMANCE_SEAT {
        uuid performance_id PK, FK
        text code PK
        bigint price_minor
        text state
        uuid booking_id FK
    }
    SEAT_HOLD {
        uuid booking_id PK
        uuid performance_id FK
        text seat_codes
        bigint amount_minor
        timestamptz expires_at
        text state
        text reason
    }
    PROCESSED_SEAT_COMMAND {
        uuid message_id PK
    }
    SEAT_HOLD_RESPONSE_OUTBOX {
        uuid id PK
        uuid saga_id
        timestamptz created_at
        timestamptz processed_at
        jsonb payload
        text outbox_status
        int version
    }
```

- `performance_seat(performance_id, code)` identifies one seat allocation per performance.
- `processed_seat_command(message_id)` makes command deduplication transactional.
- The active-hold index supports expiry scans. Each outbox indexes `(outbox_status, created_at, id)`.

## CQRS

The JPA catalog adapter reads `performance_catalog_m_view` and joins live seat state. Catalog changes refresh the materialized view through triggers. Hold, release, and confirmation update only live rows. The write adapter keeps PostgreSQL seat locks for allocation and uses `SKIP LOCKED` for expiry workers.
