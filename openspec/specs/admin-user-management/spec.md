# admin-user-management Specification

## Purpose
Lets administrators create user accounts, change their role and deactivate them from the control panel, without deleting any data.

## Requirements

### Requirement: Administrators create accounts
The GraphQL mutation `createUser(input: CreateUserInput!): CreatedUser!` SHALL require the role `ADMIN`. `CreateUserInput` SHALL contain `email` and `role`, both required. The system SHALL normalize the email and generate the username as in registration. The new account SHALL have status `ACTIVE`.

#### Scenario: Administrator creates a user
- **WHEN** an administrator calls `createUser` with email `ana@example.com` and role `USER`
- **THEN** the response contains `user` with status `ACTIVE`, role `USER` and username `ana`

#### Scenario: Created user can sign in with the temporary password
- **WHEN** a client signs in as the created account with `temporaryPassword` from `mobile`
- **THEN** the sign-in succeeds, because the role is `USER` and the status is `ACTIVE`

#### Scenario: Email already in use
- **WHEN** an administrator calls `createUser` with an email that an account already uses, in any letter case
- **THEN** the response has an error whose `extensions.code` is `EMAIL_TAKEN`
- **AND** no account is created

#### Scenario: Invalid email
- **WHEN** an administrator calls `createUser` with email `not-an-email`
- **THEN** the response has an error whose `extensions.code` is `VALIDATION_FAILED` and whose `extensions.field` is `email`
- **AND** no account is created

#### Scenario: Non-administrator creates an account
- **WHEN** an account without role `ADMIN` calls `createUser`
- **THEN** the request is rejected with `extensions.classification` `FORBIDDEN` and no account is created

### Requirement: Created accounts get a temporary password
The system SHALL generate for each created account a temporary password that follows the password policy. The response SHALL contain `user` (a `UserSummary`) and `temporaryPassword`. `temporaryPassword` SHALL be returned only in that response and SHALL NOT be stored in plain text.

#### Scenario: Temporary password follows the policy
- **WHEN** an administrator creates an account
- **THEN** `temporaryPassword` follows the password policy

#### Scenario: Temporary password is returned once
- **WHEN** an administrator creates an account and later reads the account with `users`
- **THEN** the later response contains no password field

### Requirement: Administrators change only the role and the status
The GraphQL mutation `updateUser(id: ID!, input: UpdateUserInput!): UserSummary!` SHALL require the role `ADMIN`. `UpdateUserInput` SHALL contain only `role` and `status`, both optional, and at least one SHALL be given. No other field of the account SHALL change. `status` SHALL accept `ACTIVE` and `INACTIVE` and nothing else.

#### Scenario: Administrator changes the role
- **WHEN** an administrator calls `updateUser` with `role` `ADMIN` for an account with role `USER`
- **THEN** the response contains that account with role `ADMIN`
- **AND** the account's email, username and profile fields are unchanged

#### Scenario: Administrator deactivates an account
- **WHEN** an administrator calls `updateUser` with `status` `INACTIVE` for an `ACTIVE` account
- **THEN** the response contains that account with status `INACTIVE`
- **AND** the account's refresh tokens stop being valid

#### Scenario: Administrator reactivates an account
- **WHEN** an administrator calls `updateUser` with `status` `ACTIVE` for an `INACTIVE` account
- **THEN** the response contains that account with status `ACTIVE`

#### Scenario: Status NEW does not exist
- **WHEN** an administrator calls `updateUser` with `status` `NEW`
- **THEN** the request fails with a GraphQL validation error and the account is unchanged

#### Scenario: Empty update
- **WHEN** an administrator calls `updateUser` with an input that has no `role` and no `status`
- **THEN** the response has an error whose `extensions.code` is `VALIDATION_FAILED` and whose `extensions.field` is `input`

#### Scenario: Unknown account
- **WHEN** an administrator calls `updateUser` with an `id` that no account has
- **THEN** the response has an error whose `extensions.code` is `NOT_FOUND`

#### Scenario: Personal data is not editable
- **WHEN** an administrator sends `firstName` or `email` in the `updateUser` input
- **THEN** the request fails with a GraphQL validation error and the account is unchanged

#### Scenario: Non-administrator updates an account
- **WHEN** an account without role `ADMIN` calls `updateUser`
- **THEN** the request is rejected with `extensions.classification` `FORBIDDEN` and the account is unchanged

### Requirement: Deletion is logical
The system SHALL NOT offer any operation that deletes an account. Deactivating an account is done by setting its status to `INACTIVE`.

#### Scenario: No delete operation exists
- **WHEN** a client asks the GraphQL schema for a mutation that deletes users
- **THEN** no such mutation exists

### Requirement: Account status values
An account SHALL have exactly one status, `ACTIVE` or `INACTIVE`. An account created by an administrator SHALL start as `ACTIVE`. A registered account SHALL start as `ACTIVE`. A password reset SHALL NOT change the status.

#### Scenario: Status of an administrator-created account
- **WHEN** an administrator creates an account
- **THEN** the account has status `ACTIVE`

#### Scenario: Status of a registered account
- **WHEN** a client registers an account
- **THEN** the account has status `ACTIVE`

#### Scenario: Status after a reset
- **WHEN** an administrator resets the password of an account
- **THEN** the account keeps its previous status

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

### Requirement: Administrators reset a user's password
The GraphQL mutation `resetUserPassword(id: ID!): PasswordReset!` SHALL require the role `ADMIN`. It SHALL generate a new temporary password that follows the password policy and store its hash. It SHALL NOT change the status of the account. The response SHALL contain `user` (a `UserSummary`), `temporaryPassword` and `resetToken`, which are returned only in that response. `resetToken` SHALL be valid for 24 hours and for one use only, and a new reset SHALL revoke the unused reset tokens of the account.

#### Scenario: Administrator resets a password
- **WHEN** an administrator calls `resetUserPassword` for an `ACTIVE` account
- **THEN** the response contains that account with status `ACTIVE` and a `temporaryPassword` that follows the password policy

#### Scenario: Reset password works for signing in
- **WHEN** a client signs in with the `temporaryPassword` of a reset account
- **THEN** the sign-in succeeds, and the old password no longer works

#### Scenario: Reset of an inactive account
- **WHEN** an administrator resets the password of an `INACTIVE` account
- **THEN** the account keeps status `INACTIVE`, and it cannot sign in until an administrator sets its status to `ACTIVE` with `updateUser`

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
