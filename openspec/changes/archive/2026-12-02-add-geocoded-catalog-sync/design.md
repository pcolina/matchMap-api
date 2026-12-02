# Design

## Context

The catalog import (`CatalogImportService`) upserts cities with `ON CONFLICT (city_key)`, and migration `V8_2__add_city_key.sql` made `city_key` unique. The Control Panel will compare the master catalog with the Geocoded list by position, so the import must also match by position. See proposal.md for the motivation and specs/geo-catalog/spec.md for the requirements.

Geocoded data (GeoNames, CC BY 4.0) gives positions with more decimals than the catalog needs, and the same city can come with slightly different decimals from different sources. A 4-decimal position (about 11 m) absorbs that noise.

## Goals / Non-Goals

**Goals:**
- Match cities across imports and comparisons by their position rounded to 4 decimals.
- Enforce that rule in the database, so no path can store two cities at the same position.
- Keep `city_key` stored and unique, so the existing rows, the import file format and the pins keep working.

**Non-Goals:**
- Calling Geocoded from the API (the Control Panel does it).
- Changing the GraphQL schema or adding attribution fields.
- Removing or renaming `city_key`.

## Decisions

**D1. Matching key: a stored generated column `position_key`.** A new column `position_key text GENERATED ALWAYS AS (round(latitude::numeric, 4)::text || ',' || round(longitude::numeric, 4)::text) STORED` with a unique index. The import upserts with `ON CONFLICT (position_key)`. The database then enforces the rule, and the import and the Control Panel read the same value.
- Alternative: a unique expression index on the same expression. Rejected because `ON CONFLICT` must repeat the expression exactly, which is easy to get wrong in the import and in future code.
- Alternative: match in Java before the insert. Rejected because it needs a read per row and does not prevent duplicates written by other paths.

**D2. A position that matches an existing city keeps its stored `city_key`.** On conflict the import updates `country_id` and `name`, as it does today. It does not change `city_key`, so pins and the stored label stay stable. `latitude` and `longitude` are updated with the incoming values, which keeps the stored decimals in line with the latest source.
- Note: `position_key` is recomputed by the database on each update, so it stays consistent.

**D3. The import file keeps the `city_key` column.** It stays required and validated, so the file format and the validation tests do not change. For a new position, `city_key` is stored as given and must be unique, as today.

**D4. Migration `V14__add_city_position_key.sql`.** It adds the generated column and the unique index in one migration. The applied migrations are not edited.

**D5. Duplicate positions in an existing database.** If two existing cities round to the same position, the migration fails and nothing is written. Mitigation: before merging, the administrator retires one of them (existing rule, `retireCity`). The migration is not changed to hide the problem.

**D6. ADR.** The matching rule is an architectural decision about data identity, so it gets `docs/adr/0004-match-cities-by-position.md`, written in the implementation tasks.

## Risks / Trade-offs

- [Two cities at the same 4-decimal position, such as in a large city and its airport] → The rule rejects the second one. The data set must not contain both. Mitigation: the Control Panel shows the conflict before applying, and the import reports the error line.
- [Position changes in the source move a city to a new position and create a second city] → The old city stays and must be retired by the Control Panel. Mitigation: the comparison lists it as "missing from source", and retirement is a separate, explicit action.
- [A generated column with `round(numeric)` is evaluated on each write] → Negligible for a catalog of this size.
- [`position_key` as text depends on the `numeric` text format] → Mitigation: a migration test that checks the stored value for a known position.

## Migration Plan

1. Apply `V14__add_city_position_key.sql` with `flyway migrate`. It fails without changes if duplicates exist (D5).
2. Deploy the API; the import now matches by position.
3. Rollback: revert the commit and drop the column with a new migration (`V15`). The applied `V14` is not edited.

## Open Questions

None.
