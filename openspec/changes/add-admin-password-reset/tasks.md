# Tasks

## 1. Contract

- [x] 1.1 Add `resetUserPassword(id: ID!): CreatedUser!` to `contracts/graphql/account.graphqls`, and verify a schema test lists it

## 2. Reset

- [x] 2.1 Write failing integration tests for "Administrator resets a password" and "Reset password works for signing in", then implement `resetUserPassword` with the `ADMIN` rule and the temporary password generator, and verify they pass
- [ ] 2.2 Write a failing integration test for "Reset of an inactive account", then implement the `NEW` status and verify it passes
- [ ] 2.3 Write failing integration tests for "Unknown account" and "Administrator resets their own password", then implement the errors and verify they pass
- [ ] 2.4 Write a failing integration test for "Non-administrator resets a password" asserting `FORBIDDEN` and the `FORBIDDEN` code, then verify it passes

## 3. Sessions

- [ ] 3.1 Write a failing integration test for "Refresh token stops working after a reset", then publish `PasswordChanged` from the reset and verify it passes
