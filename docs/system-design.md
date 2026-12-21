# System design

See the [architecture overview](../README.md#architecture) for service boundaries. Event and seat catalogs are provisioned before booking opens.

## Functional requirements

| Requirement | Status |
| --- | --- |
| Browse a performance and its seats, request a group of seats, and track the booking | Implemented |
| Hold every requested seat or reject the entire request, then release expired holds | Verified |
| Confirm and release held seats | Implemented and verified through the Saga |
| Collect payment, confirm seats, and issue tickets | Implemented and verified end to end |
| Cancel a successful payment after a late hold expiry | Implemented; covered by Saga unit tests |

## Non-functional requirements

| Requirement | Evidence or acceptance check |
| --- | --- |
| Correctness and idempotency | PostgreSQL tests cover competing and all-or-nothing holds, command replay, and expiry. HTTP key replay was verified. |
| Failure recovery | Business changes and outbox rows commit together. Kafka acknowledgments were verified. A broker outage and backlog recovery still need a dedicated test. |
| Performance under load | A 100,000-request contended-seat run at 100 offered requests/second is documented in the local report. It checks final consistency; the drain time and client timeouts show this is not a demonstrated 100 requests/second completion capacity. |

[API](api-design.md) · [Seat-hold flow](seat-holds.md) · [Data model](data-model.md) · [Load test plan](load-test-plan.md)
