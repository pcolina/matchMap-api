# Design

## Context

Registration (`RegistrationService`) and administrator creation (`UserAdministrationService`) each compute the username, and they currently use separate copies of the same rule. Password hashing uses `PasswordEncoder`, and the password policy regex lives in `RegistrationService.Registration`. Refresh tokens are revoked per session by `RefreshTokenService` and per account on deactivation through the `AccountDeactivated` event. See proposal.md for the motivation.

## Goals / Non-Goals

**Goals:**
- A signed-in account changes its own password with the current one.
- One username rule for `register` and `createUser`.
- Error codes for the administrator operations.
- An administrator cannot deactivate or demote themselves.

**Non-Goals:**
- Password reset by email (issue #63).
- Role-not-allowed rule (waiting for an answer, see proposal.md).

## Decisions

**Password policy in one place.** The regex moves from `RegistrationService.Registration` to a `PasswordPolicy` class used by both registration and `changePassword`. Alternative: copy the regex. Rejected because the two copies would drift.

**Username in one place.** A `UsernameAssigner` component holds the rule now duplicated in `RegistrationService` and `UserAdministrationService`. Both call it. Behaviour is unchanged for `register`.

**Change password service.** `PasswordChangeService.change(UUID accountId, String current, String next)` runs in one transaction: load account, check the current password, check the new password against the policy and against the current one, store the new hash, move `NEW` to `ACTIVE`, then publish `PasswordChanged(accountId)`. `RefreshTokenService` listens for it, like `AccountDeactivated`, and revokes every token of the account. Because the event is published inside the transaction, a failure rolls back both the password and the revocation.

**Current password check.** Uses `PasswordEncoder.matches`. A wrong current password throws `INVALID_CREDENTIALS` before anything is changed.

**Self guard.** `updateUser` receives the caller's account id from the authenticated principal. If the target id equals the caller and the request sets status `INACTIVE` or role `USER`, it throws `SELF_CHANGE_NOT_ALLOWED`. Setting the own status to `ACTIVE` or the own role to `ADMIN` stays allowed.

**Error codes.** The existing `AccountException` carries `code` and `field`. New codes: `INVALID_CREDENTIALS`, `USERNAME_TAKEN` (already exists), `SELF_CHANGE_NOT_ALLOWED`. `FORBIDDEN` is added as `extensions.code` for administrator operations through the exception resolver that already handles security errors.

**Contract.** `contracts/graphql/account.graphqls` gains `input ChangePasswordInput { currentPassword: String! newPassword: String! }` and `changePassword(input: ChangePasswordInput!): User!` in `Mutation`.

## Risks / Trade-offs

- [Revoking every session also signs out the device that made the change] → The client signs in again. Accepted as the stricter default.
- [Access tokens stay valid until they expire after a password change] → Same as deactivation: the status and role are read per request, but the password is not part of the token. Accepted.
- [Moving the regex can break `register` validation] → Covered by the existing `RegisterIT` and `PasswordStorageIT` scenarios, which must stay green.

## Migration Plan

No database change. Rollback is a code revert; no data is written in a new format.
