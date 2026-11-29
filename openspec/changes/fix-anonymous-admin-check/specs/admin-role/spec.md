## ADDED Requirements

### Requirement: Anonymous calls to administrator-only operations are unauthorized
An anonymous request, one without an access token, to any operation that requires the `ADMIN` role SHALL be rejected with `extensions.classification` `UNAUTHORIZED` and SHALL change nothing. Such a request SHALL NOT produce an internal error. A signed-in account without the `ADMIN` role SHALL keep being rejected with `extensions.classification` `FORBIDDEN`.

#### Scenario: Anonymous client reads the prohibited words
- **WHEN** an anonymous client sends `{ prohibitedWords { id word } }` to `/graphql`
- **THEN** the response has an error whose `extensions.classification` is `UNAUTHORIZED`
- **AND** the response has no `INTERNAL_ERROR` classification
- **AND** the response has no `prohibitedWords` data

#### Scenario: Anonymous client changes the catalog
- **WHEN** an anonymous client sends a catalog-changing mutation, such as `createCountry`, to `/graphql`
- **THEN** the response has an error whose `extensions.classification` is `UNAUTHORIZED`
- **AND** no catalog row changes

#### Scenario: Signed-in non-administrator reads the prohibited words
- **WHEN** a signed-in account without the `ADMIN` role sends `{ prohibitedWords { id word } }` to `/graphql`
- **THEN** the response has an error whose `extensions.classification` is `FORBIDDEN`
- **AND** the response has no `prohibitedWords` data
