# Tasks

Each task is one commit. Each task starts with its failing test, run and shown failing, then the minimum code to pass it, then refactor.

## 1. Contract

- [x] 1.1 Write the failing schema test in `contracts/graphql` loading: the schema defines `setCityPins(pins: [CityPinInput!]!): [CityPin!]!`, `CityPinInput` with `cityId`, `status`, `startDate` and `endDate`, `CityPin` with `startDate` and `endDate`, and no `setCityPin`. Run it and show it failing.
- [x] 1.2 Replace `setCityPin` in `contracts/graphql/places.graphqls` with `setCityPins`, add `CityPinInput`, and add `startDate` and `endDate` to `CityPin`. Make 1.1 pass.

## 2. Database

- [x] 2.1 Write the failing Testcontainers test: a `WANT_TO_GO` row with a `start_date` is rejected by the database. Run it and show it failing.
- [x] 2.2 Write the failing Testcontainers test: a row with `end_date` before `start_date` is rejected by the database. Run it and show it failing.
- [x] 2.3 Add `V15__add_city_pin_visit_period.sql` with the nullable `start_date` and `end_date` columns and the two check constraints `ck_user_city_pin_wanted_no_dates` and `ck_user_city_pin_dates_order`. Make 2.1 and 2.2 pass. Do not edit V9 or any applied migration.

## 3. Setting pins as a list

- [x] 3.1 Write the failing test for scenario "Several cities in one call keep their own status" in `travel-pins`: one call with three cities, each with a different status, stores three pins. Run it and show it failing.
- [x] 3.2 Write the failing test for scenario "One invalid item rejects the whole list": a list of three where the third city is retired stores nothing, not even the first two. Run it and show it failing.
- [x] 3.3 Write the failing test for scenario "Empty list is rejected": the error has `extensions.field` `pins` and nothing is stored. Run it and show it failing.
- [x] 3.4 Write the failing test for scenario "Repeated city in one list is rejected": the error has `extensions.field` `pins[2].cityId`. Run it and show it failing.
- [x] 3.5 Write the failing test for scenario "Pin of a city that does not exist is rejected": the error has `extensions.field` `pins[1].cityId`. Run it and show it failing.
- [ ] 3.6 Write the failing test for scenario "Unknown status is rejected": the error has `extensions.field` `pins[0].status`. Run it and show it failing. Before writing it, check how Spring for GraphQL reports an invalid enum value in an input list; if it cannot give the field path, stop and ask, because the spec requires it.
- [x] 3.7 Write the failing test for scenario "Large list is accepted": 500 distinct cities as `VISITED` store 500 pins. Run it and show it failing.
- [x] 3.8 Implement `CityPinService.setPins` and the `setCityPins` mutation with the validation order of design D4 and the index in `GeoException` of design D5, in one transaction. Make 3.1 to 3.7 pass.

## 4. Visit period

- [x] 4.1 Write the failing test for scenario "Visited city with a start and an end date": the dates are stored and returned. Run it and show it failing.
- [x] 4.2 Write the failing test for scenario "Lived city with only a start date": the pin has a start date and no end date. Run it and show it failing.
- [x] 4.3 Write the failing test for scenario "Pin without dates returns null dates": `startDate` and `endDate` are `null` in the response. Run it and show it failing.
- [x] 4.4 Write the failing test for scenario "Wanted city with a date is rejected": the error has `extensions.field` `pins[0].startDate`. Run it and show it failing.
- [x] 4.5 Write the failing test for scenario "End date before start date is rejected": the error has `extensions.field` `pins[0].endDate`. Run it and show it failing.
- [x] 4.6 Write the failing test for scenario "Date that does not exist is rejected": `2026-02-30` gives `extensions.field` `pins[0].startDate`. Run it and show it failing.
- [x] 4.7 Write the failing test for scenario "Date in another format is rejected": `01/05/2026` gives `extensions.field` `pins[0].startDate`. Run it and show it failing.
- [x] 4.8 Implement the date parsing in strict ISO form and the date rules of design D2 and D4, and return the dates in `CityPin`. Make 4.1 to 4.7 pass.

## 5. Replacement and reads

- [x] 5.1 Write the failing test for scenario "Pinning again replaces the visit period": one pin is replaced by a new status and no dates. Run it and show it failing.
- [x] 5.2 Write the failing test for `cityPins`: a pin stored with dates is returned with those dates, and a pin stored before V15 is returned with `null` dates. Run it and show it failing.
- [x] 5.3 Make 5.1 and 5.2 pass, keeping the replacement semantics of design D6.

## 6. Remove the single-city mutation

- [x] 6.1 Write the failing test that `setCityPin` is no longer part of the schema or the controller. Run it and show it failing.
- [x] 6.2 Remove `setCityPin` from the controller and the service and delete the tests that called it, keeping their scenarios covered by the list tests above. Make 6.1 pass.

## 7. Checks

- [x] 7.1 Confirm that the scenarios "Pin without a token is rejected", "Pins are not shared between users", "Remove an existing pin", "Read own pins" and "Country status is derived from its cities" still pass, and that each is named in its test class.
- [ ] 7.2 Run the full check and paste the summary in the PR description.
