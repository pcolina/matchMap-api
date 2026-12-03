# Design

## Context

Today the mutation `setCityPin(cityId, status)` pins one city per call. `CityPinService.setPin` checks that the city exists and is not retired, then upserts one row in `user_city_pin` (created in V9, primary key `(user_id, city_id)`, status check `VISITED`, `WANT_TO_GO`, `LIVED`). The table has no dates. The latest migration is V14, and applied migrations are never edited. The `cityPins` query returns `CityPin` with `city` and `status` only. Errors reach the client as `extensions.code`, `extensions.field` and `extensions.classification`, as the `travel-pins` spec already defines.

**Contract baseline:** `e575f28` (the `main` commit this change branches from). Before each task that calls the API, `contracts/` is checked for changes since this commit with `git -C C:\workspace\pablo\matchmap-api log --oneline e575f28..HEAD -- contracts/`.

## Goals / Non-Goals

**Goals:**
- One call pins any number of cities, each with its own status and optional visit period.
- The whole list is validated before anything is written, and it is stored in one transaction.
- Errors name the item that failed, by its zero-based index in the list, so a client can highlight it.
- Dates are stored and returned, so a client can show the period of each pin.

**Non-Goals:**
- Villages and places outside the catalog.
- Changing `removeCityPin`, the derived country status or `visitedCities`.
- Partial updates of a pin's dates without its status.
- Date-range queries or filters.

## Decisions

**D1. Replace the mutation with a list.** `setCityPin` is removed and `setCityPins(pins: [CityPinInput!]!): [CityPin!]!` takes its place. `CityPinInput` has `cityId: ID!`, `status: PinStatus!`, `startDate: String` and `endDate: String`. Returned pins keep the input order. Alternative rejected: keeping both mutations. The user chose a single operation, and two write paths would need the same validation twice.

**D2. Dates are `String` in ISO format, validated in the API.** The contract uses `String` rather than a `Date` scalar, because a scalar would need a library the design does not list (see the proposal: no new dependencies). The API parses each value with `LocalDate.parse` in strict ISO form (`uuuu-MM-dd`, `ResolverStyle.STRICT`), so `2026-02-30` and `01/05/2026` are both rejected. Alternative rejected: a custom scalar, because it adds a dependency and a second place where the format is defined.

**D3. Storage: two nullable `date` columns in V15.** A new migration `V15__add_city_pin_visit_period.sql` adds `start_date date NULL` and `end_date date NULL` to `user_city_pin`. It does not edit V9 or any applied migration. It adds two check constraints as a second line of defence behind the API:
- `ck_user_city_pin_wanted_no_dates`: a `WANT_TO_GO` row has both dates null.
- `ck_user_city_pin_dates_order`: when both dates are present, `end_date >= start_date`.

**D4. Validation order and atomicity.** `CityPinService.setPins` runs in one `@Transactional` method and checks the whole list before the first write:
1. The list is not empty.
2. Every `cityId` is a valid UUID and no `cityId` is repeated (the error points at the second occurrence).
3. Every city exists and is not retired (reuses the existing lookup).
4. Every status is one of the three values, and every date follows D2 and the `WANT_TO_GO` and order rules.

Only after all checks pass does it upsert each item. Any failure throws before a write, and the transaction rolls back anyway. Alternative rejected: validating each item as it is written and relying on rollback, because the error would not name the right item consistently.

**D5. Field paths in errors.** `GeoException` gains an index so that a failure produces `extensions.field` `pins[<index>].cityId`, `pins[<index>].status`, `pins[<index>].startDate` or `pins[<index>].endDate`. An empty list uses `pins`. The `cityNotFound` and `cityRetired` paths keep their codes and gain the index.

**D6. Replacement semantics.** Each item replaces the whole pin for its city: status, start date and end date. A pin that is not in the list is untouched. This matches the current behaviour of pinning again, and avoids merging dates across calls.

**D7. No maximum size.** The API does not limit the list, as the user chose. The upserts run one by one inside the transaction. For the MVP this is acceptable; a batched upsert is a later optimisation if large lists become common.

**D8. `CityPin` exposes the dates.** `CityPin` gets `startDate: String` and `endDate: String`, both nullable, and `cityPins` returns them. Because `CityPin` is a record, `startDate` and `endDate` are added to it. Existing pins created before V15 read as `null` dates.

**D9. Field path for an invalid status in a list.** GraphQL validates an enum value before any resolver runs. For `setCityPins`, an invalid `status` produces a validation error with no `extensions.field`; its path (`pins[i].status`) appears only in the message text. A `WebGraphQlInterceptor` (new component, `geo` package) reads the errors of the response and, for each validation error whose message names an argument `pins[<index>].status`, adds `extensions.field = "pins[<index>].status"` and `extensions.code = "VALIDATION_FAILED"`. No other error is changed. The contract and the spec do not change. Alternatives rejected: changing the spec to drop the field, because the client needs the position to mark the row; making `status` a `String` in the contract, because it removes the enum type from the schema. This is the only new component in this change and adds no dependency.

## Risks / Trade-offs

- **Breaking client change.** Web and mobile call `setCityPin` today. They must move to `setCityPins`, and the proposal marks this as **BREAKING**. Mitigation: the change is announced in the contract description and in the PR.
- **Rollback is the safety net, not the first check.** D4 validates before writing, so a rollback should not be needed for validation. If a city is retired between the check and the write, the transaction is rolled back and the client gets an error and no pins. This race is accepted for the MVP.
- **Loop-based upserts for large lists.** D7 accepts one statement per item. A list of hundreds of cities is a few hundred statements in one transaction. Measured performance is not part of this change; it is a trade-off to revisit if clients send very large lists.
- **Date order is checked twice.** The API checks it (D4) and the database checks it (D3). They must agree, and the tests cover both the API error and the constraint.
