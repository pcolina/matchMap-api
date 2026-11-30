# Spec Delta

## ADDED Requirements

### Requirement: Administrators reset a user's password
The GraphQL mutation `resetUserPassword(id: ID!): CreatedUser!` SHALL require the role `ADMIN`. It SHALL generate a new temporary password that follows the password policy, store its hash, and set the account's status to `NEW`. The response SHALL contain `user` (a `UserSummary`) and `temporaryPassword`, which is returned only in that response.

#### Scenario: Administrator resets a password
- **WHEN** an administrator calls `resetUserPassword` for another account
- **THEN** the response contains that account with status `NEW` and a `temporaryPassword` that follows the password policy

#### Scenario: Reset password works for signing in
- **WHEN** a client signs in with the `temporaryPassword` of a reset account
- **THEN** the sign-in succeeds, and the old password no longer works

#### Scenario: Reset of an inactive account
- **WHEN** an administrator resets the password of an `INACTIVE` account
- **THEN** the account has status `NEW`, and it can sign in only after an administrator sets its status to `ACTIVE` with `updateUser`

#### Scenario: Unknown account
- **WHEN** an administrator resets the password of an id that no account has
- **THEN** the error has `extensions.code` `NOT_FOUND`

#### Scenario: Administrator resets their own password
- **WHEN** an administrator calls `resetUserPassword` with their own id
- **THEN** the error has `extensions.code` `SELF_CHANGE_NOT_ALLOWED` and the password is unchanged

#### Scenario: Non-administrator resets a password
- **WHEN** an account without the role `ADMIN` calls `resetUserPassword`
- **THEN** the request is rejected with `extensions.classification` `FORBIDDEN` and `extensions.code` `FORBIDDEN`, and the password is unchanged

### Requirement: Reset ends the other sessions
A successful `resetUserPassword` SHALL revoke every refresh token of the account.

#### Scenario: Refresh token stops working after a reset
- **WHEN** a client holds a refresh token of an account and an administrator resets its password
- **THEN** refreshing with that token returns HTTP 401 with body `{"error": "invalid_refresh_token"}`
