# Tasks

## 1. Contract

- [x] 1.1 Add `resetUserPassword(id: ID!): CreatedUser!` to `contracts/graphql/account.graphqls`, and verify a schema test lists it

## 2. Reset

- [x] 2.1 Write failing integration tests for "Administrator resets a password" and "Reset password works for signing in", then implement `resetUserPassword` with the `ADMIN` rule and the temporary password generator, and verify they pass
- [x] 2.2 Write a failing integration test for "Reset of an inactive account" (status stays `INACTIVE`, sign-in refused) and update the reset scenario to expect status `ACTIVE`, then remove the status change from the reset so it keeps the status, and verify they pass
- [x] 2.3 Write failing integration tests for "Unknown account" and "Administrator resets their own password", then implement the errors and verify they pass
- [x] 2.4 Write a failing integration test for "Non-administrator resets a password" asserting `FORBIDDEN` and the `FORBIDDEN` code, then verify it passes

## 3. Sessions

- [x] 3.1 Write a failing integration test for "Refresh token stops working after a reset", then publish `PasswordChanged` from the reset and verify it passes

## 4. Remove the status NEW

- [x] 4.1 Write a failing integration test for "Administrator creates a user" expecting status `ACTIVE`, then make `createUser` create `ACTIVE` accounts and verify it passes
- [ ] 4.2 Rewrite the `ChangePasswordIT` test that expects `NEW` to `ACTIVE` as "Password change keeps an active account active", then remove the `NEW` transition from `PasswordChangeService` and verify it passes
- [ ] 4.3 Write a failing persistence test that rejects status `NEW` in `user_account`, then add migration `V12__remove_new_user_status.sql` (converts existing `NEW` rows to `ACTIVE` and replaces the check constraint) and verify it passes
- [ ] 4.4 Write failing tests that `UserStatus` exposes only `ACTIVE` and `INACTIVE` and that `updateUser` with `status` `NEW` fails validation, then remove `NEW` from the contract enum, from `UserStatus`, and from the `updateUser` check, and verify they pass
- [ ] 4.5 Run the full check, including the updated `authentication`, `account-password`, `admin-user-list` and `admin-user-management` scenarios, and verify every changed scenario has a test
