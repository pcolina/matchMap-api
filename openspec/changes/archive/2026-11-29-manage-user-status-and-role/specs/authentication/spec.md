# Spec Delta

## ADDED Requirements

### Requirement: Inactive accounts cannot sign in or refresh
An account with status `INACTIVE` SHALL NOT sign in and SHALL NOT refresh its tokens.

#### Scenario: Inactive account cannot sign in
- **WHEN** an account with status `INACTIVE` and correct credentials posts to `/api/auth/login` with `X-Client: mobile`
- **THEN** the response is HTTP 401 with body `{"error": "invalid_credentials"}` and no tokens are issued

#### Scenario: Deactivated account cannot refresh
- **WHEN** an account with status `INACTIVE` presents a refresh token that it had before deactivation
- **THEN** the response is HTTP 401 with body `{"error": "invalid_refresh_token"}`

### Requirement: Role limits the client that can sign in
An account with a role other than `USER` SHALL NOT sign in with `X-Client: mobile`. An account with a role other than `USER` SHALL sign in with `X-Client: web`.

#### Scenario: Administrator cannot sign in from mobile
- **WHEN** an account with role `ADMIN` and correct credentials posts to `/api/auth/login` with `X-Client: mobile`
- **THEN** the response is HTTP 401 with body `{"error": "invalid_credentials"}` and no tokens are issued

#### Scenario: Administrator signs in from web
- **WHEN** an account with role `ADMIN`, status `ACTIVE` and correct credentials posts to `/api/auth/login` with `X-Client: web`
- **THEN** the response is HTTP 200 with an `accessToken`

### Requirement: New and active users sign in with either client
An account with role `USER` and status `NEW` or `ACTIVE` SHALL sign in with `X-Client: web` or `mobile`.

#### Scenario: New user signs in with the temporary password
- **WHEN** an account with role `USER` and status `NEW` posts its correct credentials to `/api/auth/login` with `X-Client: mobile`
- **THEN** the response is HTTP 200 with tokens

### Requirement: Refused sign-ins look like a wrong password
A sign-in refused because of the account's status or role SHALL return the same HTTP 401 response as a wrong password, with body `{"error": "invalid_credentials"}`, so that the response does not reveal the role or the status of the account.

#### Scenario: Refused sign-in has the same body as a wrong password
- **WHEN** a client signs in to an `INACTIVE` account or to an `ADMIN` account from `mobile`, and separately signs in with a wrong password
- **THEN** all the responses have HTTP 401 and body `{"error": "invalid_credentials"}`

### Requirement: Operations are limited by the role of the account
A MatchMap operation SHALL require the role `USER`. An administration operation SHALL require a role other than `USER`, except the user management operations of `admin-user-management` and the `users` query of `admin-user-list`, which SHALL require the role `ADMIN`. The `me` query SHALL be available to any signed-in account. An operation without a declared rule SHALL be rejected. A breach SHALL return `extensions.classification` `FORBIDDEN` and change nothing.

#### Scenario: User calls a MatchMap operation
- **WHEN** an account with role `USER` calls a MatchMap operation such as adding a pin
- **THEN** the operation is performed

#### Scenario: Administrator calls a MatchMap operation
- **WHEN** an account with role `ADMIN` calls a MatchMap operation such as adding a pin
- **THEN** the request is rejected with `extensions.classification` `FORBIDDEN` and no pin is added

#### Scenario: Administrator calls an administration operation
- **WHEN** an account with role `ADMIN` calls an administration operation such as `users`
- **THEN** the operation is performed

#### Scenario: User calls an administration operation
- **WHEN** an account with role `USER` calls an administration operation such as `users`
- **THEN** the request is rejected with `extensions.classification` `FORBIDDEN` and no data is returned

#### Scenario: Any signed-in role reads its own account
- **WHEN** an account with role `ADMIN` or `USER` calls `me`
- **THEN** the response contains its account

#### Scenario: Operation without a declared rule
- **WHEN** a GraphQL operation is added without a role rule
- **THEN** the build fails the test that lists every operation and its rule

### Requirement: Role and status are read on every request
For every signed-in request the system SHALL read the account's current role and status from the database and SHALL NOT trust the role carried by the token. A role change SHALL apply to the next request without a new sign-in. A request with a valid token from an account whose status is `INACTIVE` SHALL be rejected with `extensions.classification` `UNAUTHORIZED`.

#### Scenario: Role change applies without a new sign-in
- **WHEN** an account has role `USER`, signs in, and an administrator changes its role to `ADMIN`, and the account then calls an administration operation with the same token
- **THEN** the operation is performed

#### Scenario: Deactivation applies to a valid token
- **WHEN** an account with a valid access token is set to `INACTIVE` and then calls `me`
- **THEN** the response has an error whose `extensions.classification` is `UNAUTHORIZED`
