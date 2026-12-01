# Tasks

Each task is one commit. Each task starts with its failing test, run and shown failing, then the minimum code to pass it, then refactor.

## 1. Contract

- [x] 1.1 Update the description of `importCatalog` in `contracts/graphql/places.graphqls` to state that cities are matched by position rounded to 4 decimal places and not by city key. No field changes. Verified by reading the contract and by the test in 2.1 passing against the contract's behaviour.

## 2. Database position key

- [x] 2.1 Write the failing Testcontainers test for scenario "City position is unique at 4 decimal places" in `geo-catalog`: insert two cities with positions that round to the same 4-decimal position and expect the second insert to be rejected. Run it and show it failing.
- [x] 2.2 Write the failing Testcontainers test for scenario "Positions that differ at the 5th decimal are the same position": insert `40.41684, -3.70384` after `40.4168, -3.7038` and expect the database to reject it. Run it and show it failing.
- [x] 2.3 Add migration `V14__add_city_position_key.sql` with a stored generated column `position_key` and a unique index on it. Make 2.1 and 2.2 pass.
- [x] 2.4 Write the failing Testcontainers test for decision D5: a database at version V13 with two cities at the same rounded position, when migrated to V14, fails and leaves the cities unchanged. Run it and show it failing, then make it pass without editing V14 after it has been applied.

## 3. Import matches by position

- [x] 3.1 Write the failing test for scenario "Row with a known position updates the stored city": import a row for Madrid's position with a slightly different 5th decimal and expect one city, Madrid, updated. Run it and show it failing.
- [x] 3.2 Write the failing test for scenario "Row with a new position creates a city": import a row with an unknown position and expect one new city. Run it and show it failing.
- [x] 3.3 Write the failing test for scenario "Two rows with the same position in one file reject the file": expect nothing written and the line number of the second row reported. Run it and show it failing.
- [ ] 3.4 Change the upsert in `CatalogImportService` to `ON CONFLICT (position_key)`, keep `city_key` unchanged on conflict, and validate duplicate positions within the file. Make 3.1 to 3.3 pass.
- [ ] 3.5 Confirm that the existing tests for scenarios "Invalid row rejects the whole file", "Re-running the import creates no duplicates" and "Requests do not read the data set" still pass, and that they are named in the test class. Refactor if needed.

## 4. Decision record

- [ ] 4.1 Write `docs/adr/0004-match-cities-by-position.md` with the decision D1 and its alternatives from design.md.
