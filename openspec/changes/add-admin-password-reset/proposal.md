# Proposal

## Why

When a user forgets their password, or an account was created with a temporary password that was lost, the control panel has no way to give that user a new password. The only option is to create another account, which is wrong. Users cannot reset their own password without the old one either, and email delivery is not in place yet (issue #63).

The status `NEW` is also removed. It was meant to mark accounts with a temporary password, but it cannot do that reliably: a reset would have to move an account to `NEW`, and an `INACTIVE` account would then become able to sign in. Account status only needs `ACTIVE` and `INACTIVE`.

## What Changes

- New mutation `resetUserPassword(id: ID!): CreatedUser!`, for administrators only (the `users` area, role `ADMIN`).
- It generates a new temporary password with the same rule as `createUser` and stores its hash. It returns `user` and `temporaryPassword`, the password is returned once.
- The reset does not change the status of the account. An `ACTIVE` account stays `ACTIVE`, and an `INACTIVE` account stays `INACTIVE` and cannot sign in until an administrator sets it to `ACTIVE` with `updateUser`.
- All refresh tokens of the account are revoked, so existing sessions stop working.
- An administrator cannot reset their own password with this operation; they use `changePassword`.
- Errors: `NOT_FOUND` for an unknown account, `SELF_CHANGE_NOT_ALLOWED` for the own account, `FORBIDDEN` for a caller without the role.
- `resetUserPassword` also returns `resetToken`: a random, single-use token valid for 24 hours. In this version it is returned only to the administrator, as a provisional way to deliver it until email exists (issue #68).
- New mutation `completePasswordReset(input: CompletePasswordResetInput!): Boolean!`, without a session. It takes `token` and `newPassword`, checks that the token exists, is not used and has not expired, applies the password policy, stores the new hash, marks the token as used and revokes the refresh tokens of the account.
- Error `INVALID_RESET_TOKEN` for an unknown, used or expired token.
- Removal of the status `NEW` from the whole API and database:
  - `UserStatus` and the contract enum keep only `ACTIVE` and `INACTIVE`.
  - `createUser` creates `ACTIVE` accounts.
  - `changePassword` no longer moves an account from `NEW` to `ACTIVE`; it keeps the status.
  - `updateUser` no longer has a `NEW` value to reject, because GraphQL rejects it as an unknown enum value.
  - Migration `V12` moves every existing `NEW` account to `ACTIVE` and replaces the check constraint. Migration `V11` is not edited.

Decisions taken in this proposal (to be reviewed):

- The reset does not send email. The temporary password and the reset token are only shown to the administrator, as in `createUser`, until issue #68.
- Tokens are stored only as SHA-256 hashes and are never written to logs.
- The temporary password is not forced to change. Without `NEW`, the API cannot tell that an account still has a temporary password. Tracking that (for example a `mustChangePassword` flag) is out of scope and is decided later.

## Capabilities

### New Capabilities
- None.

### Modified Capabilities
- `admin-user-management`: adds the password reset operation and its errors; `createUser` creates `ACTIVE` accounts; `updateUser` no longer mentions `NEW`; the status values are `ACTIVE` and `INACTIVE`.
- `account-password`: removes the rule that moves an account from `NEW` to `ACTIVE`.
- `authentication`: accounts with role `USER` and status `ACTIVE` sign in; `NEW` is removed.
- `admin-user-list`: the listed status is `ACTIVE` or `INACTIVE`.

## Impact

- Contract `contracts/graphql/account.graphqls`: mutation `resetUserPassword`; enum `UserStatus` without `NEW`.
- Code: `UserStatus`, `UserAdministrationService`, `PasswordChangeService`, `AccountGraphqlController`, `AccountException`.
- Database: migrations `V12__remove_new_user_status.sql` and `V13__create_password_reset_token.sql`. `V11` is not edited.

## Out of scope

- Email delivery of the temporary password (issue #63).
- Self-service reset without the old password (issue #63).
- Showing the temporary password again after the response.
- Forcing a change of a temporary password (no decision yet).
- The public "forgot my password" request and the email delivery of the token (issues #63 and #68).

## Depends on

- `add-password-change-and-user-guards` (merged in PR #66): password policy, temporary password generator, `PasswordChanged` revocation and the self-change guard.
