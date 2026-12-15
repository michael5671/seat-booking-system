# Planned Payment Saga

Booking currently ends at `PENDING_PAYMENT` or hold expiry. The following workflow is a design for the next phase.

```mermaid
sequenceDiagram
    participant B as Booking Saga
    participant I as Seat Inventory
    participant P as Payment

    B->>I: Hold requested seats
    I-->>B: Seats held with quote and expiry
    B->>P: Charge accepted amount for booking
    alt Payment rejected
        P-->>B: Payment failed
        B->>I: Release hold
    else Payment succeeds
        P-->>B: Payment succeeded
        B->>I: Confirm hold for the same booking
        alt Active hold confirmed
            I-->>B: Seats confirmed
            B->>B: Commit confirmed booking and tickets
        else Hold expired or confirmation definitively rejected
            I-->>B: Confirmation rejected
            B->>P: Refund captured payment
            P-->>B: Refund outcome
        end
    end
```

Booking will coordinate the Saga by booking ID. Payment and refund operations need persisted idempotency keys. If the payment or seat confirmation result is uncertain, reconcile it with the owning service before compensating. Emit tickets only after successful payment and confirmed seats, with a uniqueness rule per booking item.
