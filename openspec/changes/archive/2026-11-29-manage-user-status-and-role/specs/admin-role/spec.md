# Spec Delta

## RENAMED Requirements

- FROM: `### Requirement: Catalog changes require the ADMIN role`
- TO: `### Requirement: Catalog changes require an administration role`

## MODIFIED Requirements

### Requirement: Accounts have a role

Every account SHALL have exactly one role, either `ADMIN` or `USER`. A new account registered by a client SHALL have the role `USER`. An administrator creating an account SHALL choose its role. The subscription plan SHALL NOT be a role. Roles are not cumulative: an account with one role does not have the rights of another role. An administrator SHALL change the role of an account only through `updateUser` in the `admin-user-management` capability.

#### Scenario: New account gets the default role
- **WHEN** a new account is registered
- **THEN** the account has the role `USER`

#### Scenario: Administrator-created account has the role it was given
- **WHEN** an administrator creates an account with role `ADMIN`
- **THEN** the account has the role `ADMIN` and not the role `USER`

### Requirement: Catalog changes require an administration role

The operations that change the geographic catalog SHALL require an account whose role is not `USER`. A request from an account with role `USER` SHALL be rejected with `extensions.classification` `FORBIDDEN` and SHALL change nothing. The `me` query SHALL return the `role` of the signed-in account.

#### Scenario: Administrator changes the catalog
- **WHEN** an account with role `ADMIN` calls a catalog-changing operation
- **THEN** the operation is performed

#### Scenario: Non-administrator changes the catalog
- **WHEN** an account with role `USER` calls a catalog-changing operation
- **THEN** the request is rejected with `extensions.classification` `FORBIDDEN` and no catalog row changes

#### Scenario: Me returns the role
- **WHEN** a signed-in account calls `me`
- **THEN** the response contains its `role`

### Requirement: First administrator

The first `ADMIN` account SHALL be set by a database command that the operator runs and documents. Administrators MAY grant or revoke the `ADMIN` role of other accounts through `updateUser` in the `admin-user-management` capability.

#### Scenario: First administrator is set by the database command
- **WHEN** the operator runs the documented command for an existing account
- **THEN** that account has the `ADMIN` role

#### Scenario: Administrator grants the ADMIN role
- **WHEN** an administrator calls `updateUser` with role `ADMIN` for another account
- **THEN** that account has the `ADMIN` role
