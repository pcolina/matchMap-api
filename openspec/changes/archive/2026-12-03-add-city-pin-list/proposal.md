# Proposal

Issue: #74 (`Closes #74`)

## Why

A user records a trip, not one city at a time. Today `setCityPin` accepts one city per call, so marking a trip with several cities means several requests and no way to send them as one unit. Each city in a trip can have its own status, and a `VISITED` or `LIVED` city often has a period: when the user lived there or when they visited it. The pins do not store that period yet.

## What Changes

- **BREAKING**: the mutation `setCityPin(cityId, status)` is replaced by `setCityPins(pins: [CityPinInput!]!): [CityPin!]!`. Clients that call `setCityPin` must send a list of one element.
- Each `CityPinInput` has `cityId: ID!`, `status: PinStatus!`, and optional `startDate` and `endDate`. Each element sets the status of one city independently.
- `startDate` and `endDate` are dates in ISO format `YYYY-MM-DD`. They are accepted only for `VISITED` and `LIVED`. For `WANT_TO_GO` they are rejected.
- When both dates are present, `endDate` must not be before `startDate`. A date that does not exist (for example `2026-02-30`) is rejected.
- The call is all or nothing. If any element is invalid, the call fails and no pin in the list is stored.
- An empty list is rejected. A `cityId` that appears twice in the same list is rejected. The list has no maximum size.
- A city that is retired or does not exist is rejected, as the specs already require.
- Pinning a city that already has a pin replaces its status and its dates.
- `CityPin` exposes `startDate` and `endDate` as optional fields, so clients can show the period of each pin.
- `removeCityPin`, `cityPins`, the derived country status and `visitedCities` keep their current behaviour.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `travel-pins`: the pinning requirement changes from one city per call to a list of cities, each with its own status and optional visit dates. Validation of the list, and the dates exposed in `CityPin`, are new.

## Out of scope

- Villages and places that are not in the catalog. They cannot be pinned by this change. Their storage is a separate business decision, tracked outside this change.
- Changing `removeCityPin` or the derived country status.
- Any reminder or notification about visit dates.
- Editing a single pin's dates without re-sending its status. The list call replaces the whole pin.
- Changing the catalog or its import.
- Sharing pins between users. The rule that pins belong to one user is unchanged.

## Depends on

- `travel-pins`: the current pin behaviour that this change modifies.
- `geo-catalog`: a pin references a city of the catalog, and retired cities cannot be pinned.
- `authentication`: pin operations still require a valid access token, and the error classification is unchanged.

## Impact

- `contracts/graphql/places.graphqls`: `setCityPin` replaced by `setCityPins`, new input `CityPinInput`, new optional fields `startDate` and `endDate` on `CityPin`.
- Database: a Flyway migration adds nullable `start_date` and `end_date` columns to the table that stores city pins. Existing applied migrations are not edited.
- API: the pin service validates the whole list before writing, and writes it in one transaction.
- Tests: Testcontainers tests for atomic writes, duplicate and empty lists, date rules, and the replacement of existing pins.
- No new dependencies. Dates are validated in the API as strings in ISO format, so no date scalar library is added.
