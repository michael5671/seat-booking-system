# Seat hold workflow

![Implemented seat hold flow](diagrams/seat-hold-flow.svg)

[Open flow diagram](diagrams/seat-hold-flow.html) · [SVG](diagrams/seat-hold-flow.svg)

`POST /bookings` creates a `PENDING_HOLD` booking and a `HOLD` outbox row in one transaction, then returns `202`. The outbox dispatcher publishes to `ticket-seat-hold-commands`. Seat Inventory deduplicates the command, locks requested seats in seat-code order, and either holds the entire selection or rejects it. It writes the result and its outbox row together. The result travels through `ticket-seat-hold-results`, and Booking applies `PENDING_PAYMENT` or `HOLD_REJECTED`. Both topics use booking ID as the Kafka key.

![Implemented booking hold states](diagrams/booking-state.svg)

[Open state diagram](diagrams/booking-state.html) · [SVG](diagrams/booking-state.svg)

An active hold that expires releases its seats and sends `EXPIRED`; Booking then applies `HOLD_EXPIRED`. The [Payment Saga](payment-saga.md) sends `CONFIRM` after payment succeeds or `RELEASE` after payment fails. Booking and Inventory use scheduled outbox dispatch by default; PostgreSQL CDC can be enabled instead. Consumers tolerate repeated delivery through persisted command IDs or guarded state transitions.
