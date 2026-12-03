# Spec Delta

## MODIFIED Requirements

### Requirement: A user pins a city with one status

The signed-in user SHALL be able to pin one or more cities of the catalog in a single call. Each city in the call SHALL have its own status: `VISITED`, `WANT_TO_GO` or `LIVED`. The pins SHALL belong to that user only. A user SHALL have at most one pin per city: pinning a city that already has a pin SHALL replace its status and its visit period. A city where the user lives SHALL be pinned as `LIVED`, which counts as a visited city.

#### Scenario: Pin a city as visited
- **WHEN** a signed-in user pins the city with id `c1` as `VISITED`
- **THEN** the user has one pin for `c1` with status `VISITED`

#### Scenario: Pinning again replaces the status
- **WHEN** a signed-in user has the city `c1` pinned as `WANT_TO_GO` and pins `c1` as `VISITED`
- **THEN** the user has exactly one pin for `c1`, with status `VISITED`

#### Scenario: Pins are not shared between users
- **WHEN** user `ana` pins the city `c1` as `VISITED` and user `bob` has no pin for `c1`
- **THEN** `bob` still has no pin for `c1`

#### Scenario: Several cities in one call keep their own status
- **WHEN** a signed-in user pins in one call the city `c1` as `VISITED`, the city `c2` as `LIVED` and the city `c3` as `WANT_TO_GO`
- **THEN** the user has one pin for each city, with the status given for that city

### Requirement: Pins require a signed-in user and an existing city

Pin operations SHALL require a valid access token. A protected operation called without a token SHALL fail with `extensions.classification` `UNAUTHORIZED`, as defined in `authentication`. Each item of a pin call SHALL reference a city that exists in the catalog; an item whose city does not exist SHALL fail with `extensions.code` `VALIDATION_FAILED` and `extensions.field` `pins[<index>].cityId`, where `<index>` is the zero-based position of the item in the list. Each item's status SHALL be one of the three allowed values; a status outside them SHALL fail with `extensions.code` `VALIDATION_FAILED` and `extensions.field` `pins[<index>].status`. No pin SHALL be stored when any of these requests fails.

#### Scenario: Pin without a token is rejected
- **WHEN** a client without an access token pins the city `c1`
- **THEN** the request fails and no pin is stored

#### Scenario: Pin of a city that does not exist is rejected
- **WHEN** a signed-in user pins a list whose second item has a city identifier that is not in the catalog
- **THEN** the request fails with `extensions.field` `pins[1].cityId` and no pin is stored

#### Scenario: Unknown status is rejected
- **WHEN** a signed-in user pins the city `c1` with the status `PREMIUM`
- **THEN** the request fails with `extensions.field` `pins[0].status` and no pin is stored

## ADDED Requirements

### Requirement: A pin list is stored all or nothing

A pin call SHALL store every item of its list or none of them. An empty list SHALL fail with `extensions.code` `VALIDATION_FAILED` and `extensions.field` `pins`. A list in which the same city identifier appears more than once SHALL fail with `extensions.code` `VALIDATION_FAILED` and `extensions.field` `pins[<index>].cityId`, where `<index>` is the position of the second occurrence. A city that is retired SHALL be rejected as defined in `geo-catalog`.

#### Scenario: One invalid item rejects the whole list
- **WHEN** a signed-in user pins a list of three cities in which the third city is retired
- **THEN** the request fails and no pin from the list is stored, not even the first two cities

#### Scenario: Empty list is rejected
- **WHEN** a signed-in user pins an empty list
- **THEN** the request fails with `extensions.field` `pins` and no pin is stored

#### Scenario: Repeated city in one list is rejected
- **WHEN** a signed-in user pins a list in which the city `c1` appears at positions 0 and 2
- **THEN** the request fails with `extensions.field` `pins[2].cityId` and no pin is stored

### Requirement: A pin list has no maximum size

A pin call SHALL accept a list of any number of cities, with no maximum size enforced by the API.

#### Scenario: Large list is accepted
- **WHEN** a signed-in user pins a list of 500 distinct cities of the catalog, each as `VISITED`
- **THEN** the user has 500 pins, one for each city

### Requirement: A pin can carry a visit period

A `VISITED` or `LIVED` pin MAY carry a `startDate` and an `endDate`. Both are optional and independent. A `WANT_TO_GO` pin SHALL NOT carry any date. The `CityPin` returned to the user SHALL expose `startDate` and `endDate`, with `null` when the pin has no date.

#### Scenario: Visited city with a start and an end date
- **WHEN** a signed-in user pins the city `c1` as `VISITED` with `startDate` `2026-05-01` and `endDate` `2026-05-10`
- **THEN** the user's pin for `c1` has those two dates and the response contains them

#### Scenario: Lived city with only a start date
- **WHEN** a signed-in user pins the city `c1` as `LIVED` with `startDate` `2024-09-01` and no `endDate`
- **THEN** the user's pin for `c1` has start date `2024-09-01` and no end date

#### Scenario: Pin without dates returns null dates
- **WHEN** a signed-in user pins the city `c1` as `VISITED` with no dates
- **THEN** the response contains `startDate` and `endDate` as `null` for `c1`

#### Scenario: Wanted city with a date is rejected
- **WHEN** a signed-in user pins the city `c1` as `WANT_TO_GO` with `startDate` `2026-06-01`
- **THEN** the request fails with `extensions.field` `pins[0].startDate` and no pin is stored

### Requirement: Visit dates are valid and in order

Each date of a pin SHALL be a valid calendar date in ISO 8601 format `YYYY-MM-DD`. When both dates are present, `endDate` SHALL NOT be before `startDate`. Each rejection SHALL fail with `extensions.code` `VALIDATION_FAILED` and the field `pins[<index>].startDate` or `pins[<index>].endDate`.

#### Scenario: End date before start date is rejected
- **WHEN** a signed-in user pins the city `c1` as `VISITED` with `startDate` `2026-05-10` and `endDate` `2026-05-01`
- **THEN** the request fails with `extensions.field` `pins[0].endDate` and no pin is stored

#### Scenario: Date that does not exist is rejected
- **WHEN** a signed-in user pins the city `c1` as `VISITED` with `startDate` `2026-02-30`
- **THEN** the request fails with `extensions.field` `pins[0].startDate` and no pin is stored

#### Scenario: Date in another format is rejected
- **WHEN** a signed-in user pins the city `c1` as `VISITED` with `startDate` `01/05/2026`
- **THEN** the request fails with `extensions.field` `pins[0].startDate` and no pin is stored

#### Scenario: Pinning again replaces the visit period
- **WHEN** a signed-in user has the city `c1` pinned as `VISITED` with `startDate` `2026-05-01` and pins `c1` as `LIVED` with no dates
- **THEN** the user has exactly one pin for `c1`, with status `LIVED` and no dates
