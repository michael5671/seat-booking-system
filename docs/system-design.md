# System design

See the [architecture overview](../README.md#architecture) for service boundaries. Event and seat catalogs are provisioned before booking opens.

## Functional requirements

| Requirement | Status |
| --- | --- |
| Browse a performance and its seats, request a group of seats, and track the booking | Implemented |
| Hold every requested seat or reject the entire request, then release expired holds | Verified |
| Confirm and release held seats | Inventory command handling implemented |
| Collect payment, confirm seats, issue tickets, and refund when necessary | Planned |

## Non-functional requirements

| Requirement | Evidence or acceptance check |
| --- | --- |
| Correctness and idempotency | PostgreSQL tests verify competing and all-or-nothing holds. HTTP key replay was verified. Kafka command deduplication is persisted, with replay testing still pending. |
| Failure recovery | Business changes and outbox rows commit together. Kafka acknowledgments were verified. A broker outage and backlog recovery still need a dedicated test. |
| Performance under load | Measure the share of holds completed within 5 seconds at a stated arrival rate. Capacity remains unmeasured. |

[API](api-design.md) · [Seat-hold flow](seat-holds.md) · [Data model](data-model.md) · [Load test plan](load-test-plan.md)
