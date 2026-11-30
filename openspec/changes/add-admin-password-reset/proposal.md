# Proposal

## Why

When a user forgets their password, or an account was created with a temporary password that was lost, the control panel has no way to give that user a new password. The only option is to create another account, which is wrong. Users cannot reset their own password without the old one either, and email delivery is not in place yet (issue #63).

## What Changes

- New mutation `resetUserPassword(id: ID!): CreatedUser!`, for administrators only (the `users` area, role `ADMIN`).
- It generates a new temporary password with the same rule as `createUser` and stores its hash. It returns `user` and `temporaryPassword`, the password is returned once.
- The account moves to status `NEW`, so the user must change the password with `changePassword` after signing in.
- All refresh tokens of the account are revoked, so existing sessions stop working.
- An administrator cannot reset their own password with this operation; they use `changePassword`.
- Errors: `NOT_FOUND` for an unknown account, `SELF_CHANGE_NOT_ALLOWED` for the own account, `FORBIDDEN` for a caller without the role.

Decisions taken in this proposal (to be reviewed):

- Resetting an `INACTIVE` account is allowed and leaves it `NEW`; to be usable it must also be reactivated with `updateUser`. Resetting does not reactivate on its own.
- The reset does not send email. The temporary password is only shown to the administrator, as in `createUser`, until issue #63.

## Capabilities

### New Capabilities
- None.

### Modified Capabilities
- `admin-user-management`: adds the password reset operation, its errors and the rule that it moves the account to `NEW`.

## Impact

- Contract `contracts/graphql/account.graphqls`: mutation `resetUserPassword`.
- Code: user administration service, GraphQL controller, the refresh token revocation already used by `PasswordChanged`.
- No database migration.

## Out of scope

- Email delivery of the temporary password (issue #63).
- Self-service reset without the old password (issue #63).
- Showing the temporary password again after the response.

## Depends on

- `add-password-change-and-user-guards` (merged in PR #66): password policy, temporary password generator, `PasswordChanged` revocation and the self-change guard.
