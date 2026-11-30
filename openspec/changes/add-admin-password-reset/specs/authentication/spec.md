# Spec Delta

## REMOVED Requirements

### Requirement: New and active users sign in with either client
An account with role `USER` and status `NEW` or `ACTIVE` signed in with `X-Client: web` or `mobile`. The status `NEW` no longer exists.

## ADDED Requirements

### Requirement: Active users sign in with either client
An account with role `USER` and status `ACTIVE` SHALL sign in with `X-Client: web` or `mobile`.

#### Scenario: Created user signs in with the temporary password
- **WHEN** an account with role `USER` and status `ACTIVE` posts its correct credentials to `/api/auth/login` with `X-Client: mobile`
- **THEN** the response is HTTP 200 with tokens
