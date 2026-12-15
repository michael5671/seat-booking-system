# Seat hold workflow

```mermaid
sequenceDiagram
    actor Client
    participant B as Booking Service
    participant BDB as Booking PostgreSQL
    participant K as Kafka
    participant I as Seat Inventory Service
    participant IDB as Inventory PostgreSQL

    Client->>B: POST /bookings with Idempotency-Key
    B->>BDB: Commit PENDING_HOLD and HOLD outbox row
    B-->>Client: 202 with booking ID
    B->>K: Dispatch HOLD
    K->>I: Deliver seat command
    I->>IDB: Deduplicate command and lock requested seats
    alt Seats available and quote accepted
        I->>IDB: Commit active hold, seat allocation and HELD outbox row
    else Seat unavailable or quote changed
        I->>IDB: Leave allocations intact and commit REJECTED result
    end
    I->>K: Dispatch hold outcome
    K->>B: Deliver seat result
    B->>BDB: Apply PENDING_PAYMENT or HOLD_REJECTED
    Client->>B: GET /bookings/{id} with customerId
    B-->>Client: Current booking state
    opt Active hold expires
        I->>IDB: Release held seats and commit EXPIRED result
        I->>K: Dispatch EXPIRED
        K->>B: Deliver expiry
        B->>BDB: Apply HOLD_EXPIRED
    end
```

```mermaid
stateDiagram-v2
    [*] --> PENDING_HOLD
    PENDING_HOLD --> PENDING_PAYMENT: HELD
    PENDING_HOLD --> HOLD_REJECTED: REJECTED
    PENDING_HOLD --> HOLD_EXPIRED: EXPIRED or RELEASED
    PENDING_PAYMENT --> HOLD_EXPIRED: EXPIRED or RELEASED
    HOLD_REJECTED --> [*]
    HOLD_EXPIRED --> [*]
```

- Booking publishes `HOLD` on `ticket-seat-hold-commands`. Inventory publishes the outcome on `ticket-seat-hold-results`. Both use booking ID as the key.
- Inventory locks seats in seat-code order and reserves the whole selection in one transaction. A conflicting seat or changed quote rejects the request.
- The outbox writes `STARTED` with the business change and marks it `COMPLETED` after Kafka acknowledges. Consumers handle repeated delivery using persisted IDs or state transitions.
- Expiry returns the seats to `AVAILABLE`. Inventory also handles `CONFIRM` and `RELEASE`. The [planned Saga](payment-saga.md) will call them from Booking after payment outcomes.
