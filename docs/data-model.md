# PostgreSQL data model

Booking, Seat Inventory, and Payment own separate databases. Their messages use booking IDs for correlation; there are no foreign keys across the databases.

![Implemented PostgreSQL model](diagrams/data-model.svg)

[Open data model diagram](diagrams/data-model.html) · [SVG](diagrams/data-model.svg)

| Database | Tables and purpose |
| --- | --- |
| Booking | `booking` stores the request and status. `booking_ticket` stores issued tickets. `seat_hold_request_outbox` and `payment_request_outbox` store commands until publication. |
| Seat Inventory | `ticket_event` and `performance` describe the catalog. `performance_seat` owns seat state and price. `seat_hold` owns active and historical holds. `processed_seat_command` deduplicates Kafka commands. `seat_hold_response_outbox` stores outcomes until publication. |
| Payment | `payments`, `credit_entry`, and `credit_history` own the credit ledger. `booking_outbox` stores payment responses until publication. |

`performance_seat(performance_id, code)` identifies one seat per performance. Inventory locks these rows for atomic multi-seat allocation and uses `SKIP LOCKED` for expiry workers. Each outbox has an `(outbox_status, created_at, id)` index.

For catalog reads, the JPA adapter uses `performance_catalog_m_view` and joins current seat state. Catalog changes refresh the materialized view; hold, release, and confirmation update the live seat rows.
