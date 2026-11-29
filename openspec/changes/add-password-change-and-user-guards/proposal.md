# Proposal

## Why

Accounts created by an administrator start with a temporary password and status `NEW`, and nothing lets the user replace it yet. Administrator operations also return errors without codes, and an administrator can deactivate or demote their own account, which can lock the last administrator out.

## What Changes

- New mutation `changePassword(input: ChangePasswordInput!): User!` for the signed-in account. It takes the current password and the new password. It works for any role. A correct change moves a `NEW` account to `ACTIVE`. Closes issue #62 when merged.
- A successful password change revokes the refresh tokens of the account, so other sessions stop working.
- `createUser` gets the same username rules as `register`, from one shared component.
- `createUser` returns `EMAIL_TAKEN`, `USERNAME_TAKEN` and `VALIDATION_FAILED` with `extensions.field`, as `register` does.
- `updateUser` returns `NOT_FOUND`, `VALIDATION_FAILED` and `SELF_CHANGE_NOT_ALLOWED`.
- Every administrator operation rejected for lack of permission returns `extensions.code` `FORBIDDEN` in addition to the classification `FORBIDDEN`.
- An administrator cannot set their own status to `INACTIVE` or change their own role to `USER`.

Decisions taken in this proposal (to be reviewed):

- A password change revokes all refresh tokens of the account, including the one in use. The client signs in again.
- The new password cannot equal the current password.
- The new password follows the password policy in `user-accounts`.

## Capabilities

### New Capabilities
- `account-password`: the signed-in account changes its own password.

### Modified Capabilities
- `admin-user-management`: adds error codes for `createUser` and `updateUser`, the shared username rule, and the self-change guard.

## Impact

- Contract `contracts/graphql/account.graphqls`: mutation `changePassword`, input `ChangePasswordInput`, mutation error codes documented.
- Code: account module (password change service, username component shared by `register` and `createUser`, guards in `updateUser`), authentication module (refresh token revocation on password change), GraphQL controller.
- No database migration.

## Out of scope

- Resetting a forgotten password by email (issue #63).
- Roles beyond `ADMIN` and `USER`.
- Editing personal data.

## Depends on

- `manage-user-status-and-role`, which is open in PR #65 and not merged yet. This change is built on its branch.

[NEEDS CLARIFICATION: "rol no permitido" is not defined. Which role assignment must be rejected, and by which rule? With only `ADMIN` and `USER` today, GraphQL already rejects unknown roles. Until this is answered, no `ROLE_NOT_ALLOWED` code is specified.]
