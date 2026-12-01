# ADR 0004: Match catalog cities by their position rounded to 4 decimals

- Status: Proposed
- Date: 2026-12-01
- Change: `add-geocoded-catalog-sync`
- Issue: none (owner-created change)

## Context

The country and city catalog is loaded by an import that matched cities by `city_key`, a hand-written label (Flyway V8_2). The Control Panel will compare the master catalog with the public Geocoded data (GeoNames, CC BY 4.0) by position, because the public source and the master catalog name the same city differently. Positions from the public source carry more decimals than the catalog stores, and the same place can come with slightly different decimals from one source to another.

See `openspec/changes/add-geocoded-catalog-sync/proposal.md` for the motivation and `design.md` for the full design.

## Decision

A city is identified by its position: latitude and longitude, each rounded to 4 decimal places (about 11 metres), with `HALF_UP` in Java and `round(numeric, 4)` in PostgreSQL. The identity is stored in a generated column `city.position_key` with a unique constraint (`uk_city_position_key`, Flyway V14).

- The catalog import matches a row by `position_key`. A match updates the stored city and keeps its stored `city_key`. A row with a new position creates a city.
- `city_key` stays stored and unique (`uk_city_key`). It is no longer used to match cities in imports.
- The database enforces the rule, so no code path can store two cities at the same position.

**Alternatives considered**

- A unique expression index with the same expression as the `ON CONFLICT` clause. Rejected: the expression must be repeated exactly in every upsert, and a mismatch is easy to make.
- Matching in Java before the insert. Rejected: it needs a read per row and does not stop duplicates written by other paths.
- Removing `city_key`. Rejected for this change: it would break the existing import file format and the stored data.

## Consequences

- Two cities closer than about 11 metres cannot both be in the catalog. Cities such as a city and its airport must be modelled as one, or the data set must not include both.
- A city whose position moves in the source by more than the rounding precision becomes a new city. The old one must be retired explicitly, as the `geo-catalog` spec requires.
- Existing databases with two cities at the same rounded position fail to migrate and keep their data. The administrator retires one of them first.
