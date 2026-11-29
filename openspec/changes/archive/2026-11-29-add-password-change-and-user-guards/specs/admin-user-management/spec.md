# Spec Delta

## ADDED Requirements

### Requirement: Administrator-created usernames follow the registration rule
An account created by `createUser` SHALL get its username with the same rule as `register`: generated from the email, unique ignoring case, and replaced by the fallback when the generated name is blocked by the moderation rules.

#### Scenario: Username from the email
- **WHEN** an administrator creates an account with email `ana.travels@example.com`
- **THEN** the username is `ana_travels`

#### Scenario: Blocked username gets the fallback
- **WHEN** an administrator creates an account whose generated username contains an active prohibited word
- **THEN** the username is `user_` followed by 8 random characters from `a-z` and `0-9`

### Requirement: Administrator operations return error codes
`createUser` SHALL return `extensions.code` `EMAIL_TAKEN` when the email is in use and `VALIDATION_FAILED` with `extensions.field` `email` when the email is invalid. `updateUser` SHALL return `NOT_FOUND` for an unknown account and `VALIDATION_FAILED` for an invalid input. Any administrator operation rejected for lack of permission SHALL return `extensions.classification` `FORBIDDEN` and `extensions.code` `FORBIDDEN`.

#### Scenario: Email in use
- **WHEN** an administrator creates an account with an email already in use
- **THEN** the error has `extensions.code` `EMAIL_TAKEN`

#### Scenario: Invalid email
- **WHEN** an administrator creates an account with email `not-an-email`
- **THEN** the error has `extensions.code` `VALIDATION_FAILED` and `extensions.field` `email`

#### Scenario: Unknown account
- **WHEN** an administrator updates an account id that does not exist
- **THEN** the error has `extensions.code` `NOT_FOUND`

#### Scenario: Missing permission
- **WHEN** an account without the `ADMIN` role calls `createUser`
- **THEN** the error has `extensions.classification` `FORBIDDEN` and `extensions.code` `FORBIDDEN`

### Requirement: Administrators cannot lock themselves out
An administrator SHALL NOT set their own status to `INACTIVE`, and SHALL NOT change their own role to `USER`. Such a request SHALL return `extensions.code` `SELF_CHANGE_NOT_ALLOWED` and SHALL change nothing.

#### Scenario: Self deactivation
- **WHEN** an administrator calls `updateUser` with their own id and status `INACTIVE`
- **THEN** the error has `extensions.code` `SELF_CHANGE_NOT_ALLOWED` and the account is unchanged

#### Scenario: Self demotion
- **WHEN** an administrator calls `updateUser` with their own id and role `USER`
- **THEN** the error has `extensions.code` `SELF_CHANGE_NOT_ALLOWED` and the account is unchanged

#### Scenario: Self reactivation stays allowed
- **WHEN** an administrator calls `updateUser` with their own id and status `ACTIVE`
- **THEN** the request succeeds
