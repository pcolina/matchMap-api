# account-password Specification

## Purpose
Lets a signed-in account replace its own password, which moves a new account from status `NEW` to `ACTIVE` and ends its other sessions.

## Requirements

### Requirement: Signed-in account changes its own password
The GraphQL mutation `changePassword(input: ChangePasswordInput!): User!` SHALL require a valid access token and SHALL change only the password of the account that owns the token. `ChangePasswordInput` SHALL contain `currentPassword` and `newPassword`, both required. The current password SHALL be checked against the stored hash. The new password SHALL follow the password policy of `user-accounts`. The response SHALL contain the account.

#### Scenario: Correct change
- **WHEN** a signed-in account sends its correct `currentPassword` and a valid `newPassword`
- **THEN** the response contains the account and the password is replaced
- **AND** the account can sign in with `newPassword` and no longer with `currentPassword`

#### Scenario: Wrong current password
- **WHEN** a signed-in account sends a `currentPassword` that does not match
- **THEN** the response has an error whose `extensions.code` is `INVALID_CREDENTIALS`
- **AND** the password is unchanged

#### Scenario: New password breaks the policy
- **WHEN** a signed-in account sends a `newPassword` that breaks the password policy
- **THEN** the response has an error whose `extensions.code` is `PASSWORD_INVALID` and whose `extensions.field` is `newPassword`
- **AND** the password is unchanged

#### Scenario: New password equals the current one
- **WHEN** a signed-in account sends the same value as `currentPassword` and `newPassword`
- **THEN** the response has an error whose `extensions.code` is `VALIDATION_FAILED` and whose `extensions.field` is `newPassword`

#### Scenario: Anonymous client
- **WHEN** an anonymous client calls `changePassword`
- **THEN** the request fails with `extensions.classification` `UNAUTHORIZED` and nothing changes

### Requirement: Changing the password activates a new account
An account with status `NEW` SHALL move to status `ACTIVE` when its password is changed successfully. An account with status `ACTIVE` SHALL keep its status.

#### Scenario: New account becomes active
- **WHEN** an account with status `NEW` changes its password successfully
- **THEN** the account has status `ACTIVE`

#### Scenario: Active account keeps its status
- **WHEN** an account with status `ACTIVE` changes its password successfully
- **THEN** the account has status `ACTIVE`

### Requirement: Password change ends the other sessions
A successful password change SHALL revoke every refresh token of the account, so that no session keeps working with the old password.

#### Scenario: Refresh token stops working after a change
- **WHEN** a client holds a refresh token of an account and that account changes its password
- **THEN** refreshing with that token returns HTTP 401 with body `{"error": "invalid_refresh_token"}`

### Requirement: Failed change changes nothing
A password change that fails for any reason SHALL NOT revoke any refresh token and SHALL NOT change the status.

#### Scenario: Wrong current password keeps sessions
- **WHEN** a client holds a refresh token and sends `changePassword` with a wrong `currentPassword`
- **THEN** refreshing with that token still returns new tokens
