# Spec Delta

## REMOVED Requirements

### Requirement: Changing the password activates a new account
An account with status `NEW` moved to status `ACTIVE` when its password was changed. The status `NEW` no longer exists, so a password change keeps the status of the account.

## ADDED Requirements

### Requirement: Password reset with a token
The GraphQL mutation `completePasswordReset(input: CompletePasswordResetInput!): Boolean!` SHALL NOT require a session. `CompletePasswordResetInput` SHALL contain `token` and `newPassword`, both required. A valid token SHALL replace the password with `newPassword`, which SHALL follow the password policy, mark the token as used, and revoke every refresh token of the account. The token SHALL be usable once.

#### Scenario: Reset with a valid token
- **WHEN** a client sends a valid unused token and a `newPassword` that follows the policy
- **THEN** the response is `true`, the account signs in with `newPassword`, and the old password no longer works

#### Scenario: Token used twice
- **WHEN** a client sends a token that was already used
- **THEN** the error has `extensions.code` `INVALID_RESET_TOKEN` and the password is unchanged

#### Scenario: Expired token
- **WHEN** a client sends a token older than 24 hours
- **THEN** the error has `extensions.code` `INVALID_RESET_TOKEN` and the password is unchanged

#### Scenario: Invalid token
- **WHEN** a client sends a token that matches no reset
- **THEN** the error has `extensions.code` `INVALID_RESET_TOKEN` and the password is unchanged

#### Scenario: New password breaks the policy
- **WHEN** a client sends a valid token and a `newPassword` that breaks the policy
- **THEN** the error has `extensions.code` `PASSWORD_INVALID` and `extensions.field` `newPassword`, the token stays unused, and the password is unchanged
