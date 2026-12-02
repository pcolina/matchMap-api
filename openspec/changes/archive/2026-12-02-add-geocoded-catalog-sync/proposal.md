# Proposal

Issue: none. The change is created by the repository owner, who may create changes without an issue.

## Why

The country and city catalog is maintained by hand. The Control Panel needs to compare the master catalog with the public data of Geocoded (https://api.geocoded.me/v2/, GeoNames data under CC BY 4.0) and list the cities that differ, so that an administrator can review and apply them. Cities are matched today by `cityKey`, a manual label. Matching by geographic position gives a key that the public source and the master catalog share, so the comparison does not depend on how each side names a city.

## What Changes

- The Control Panel calls the Geocoded endpoint `https://api.geocoded.me/v2/`, stored as a constant in its configuration so the endpoint can change later. Only this source is used now.
- The API never calls any external source. The Control Panel reads the master catalog through the existing GraphQL `countries` query and applies differences through the existing mutations.
- A city is matched across imports and comparisons by its position: latitude and longitude, each rounded to 4 decimal places. The position replaces `cityKey` as the matching key. `cityKey` stays stored and unique, so existing data and pins keep working, but it is no longer used to match cities in imports.
- Cities that the source no longer lists are retired, never deleted (existing rule, applied to the comparison).
- **BREAKING**: `importCatalog` matches cities by position, not by `cityKey`. A row whose position matches an existing city updates that city; a row with a new position creates a city.
- The API does not return attribution text in this change. Attribution is shown by the frontend and the Control Panel, tracked in MatchMap issue #71 and matchmap-control-panel issue #13.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `geo-catalog`: the requirement "Catalog is loaded once, not at request time" changes the key used to match cities across imports, from city key to rounded position. The scenario "City key is unique" is replaced by a scenario for the rounded position, and the rule that the API never calls an external source is kept.

## Out of scope

- Any call to Geocoded or to any other external source from the API.
- A review interface. Review and acceptance of each difference is done in the Control Panel, which is outside this repository.
- Other sources besides `https://api.geocoded.me/v2/`.
- Attribution text in GraphQL responses.
- Cities added by users that are not in the catalog.
- Changes to pins, country status or the visited-cities list.
- Removing the stored `cityKey` column.

## Depends on

- `geo-catalog` (openspec/specs/geo-catalog/spec.md).
- `travel-pins` (openspec/specs/travel-pins/spec.md): pins reference cities by identifier, which does not change.

## Impact

- `src/main/java/com/matchmap/api/geo/`: the import matches cities by rounded position.
- `src/main/resources/db/migration/`: a new Flyway migration adds a unique index on the rounded position. The applied migrations are not edited.
- `contracts/graphql/places.graphqls`: the description of `importCatalog` states that cities are matched by position. No field is added or removed.
- Control Panel (separate repository): calls Geocoded, compares the result with the master catalog and lists the differences. Its own change is opened in that repository.
