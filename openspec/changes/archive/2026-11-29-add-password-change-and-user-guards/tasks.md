# Tasks

## 1. Contract

- [x] 1.1 Add `ChangePasswordInput` and `changePassword(input: ChangePasswordInput!): User!` to `contracts/graphql/account.graphqls`, and verify a schema test lists them

## 2. Shared rules

- [x] 2.1 Write a failing unit test that the password policy accepts and rejects the samples of `user-accounts`, then move the regex into `PasswordPolicy`, use it in `RegistrationService` and verify the test passes and `RegisterIT` stays green
- [x] 2.2 Write a failing test that `register` and `createUser` produce the same username for the same email, then extract `UsernameAssigner` used by both and verify the test passes (scenario "Username from the email")

## 3. Change password

- [x] 3.1 Write failing integration tests for "Correct change" and "Anonymous client", then implement `changePassword` with the `PasswordChangeService` and verify they pass
- [x] 3.2 Write failing integration tests for "Wrong current password", "New password breaks the policy" and "New password equals the current one", then implement the checks and verify they pass
- [x] 3.3 Write a failing integration test for "New account becomes active" and "Active account keeps its status", then implement the status change and verify they pass
- [x] 3.4 Write a failing integration test for "Refresh token stops working after a change", then implement the `PasswordChanged` revocation and verify it passes
- [x] 3.5 Write a failing integration test for "Wrong current password keeps sessions", then verify it passes

## 4. Administrator error codes

- [x] 4.1 Write failing integration tests for "Email in use", "Invalid email" and "Missing permission" asserting the codes, then add the codes and verify they pass
- [x] 4.2 Write failing integration tests for "Username from the email" and "Blocked username gets the fallback" on `createUser`, then verify they pass with `UsernameAssigner`
- [x] 4.3 Write a failing integration test for "Unknown account" asserting `NOT_FOUND`, then verify it passes

## 5. Self guard

- [x] 5.1 Write failing integration tests for "Self deactivation" and "Self demotion", then implement the `SELF_CHANGE_NOT_ALLOWED` guard and verify they pass
- [x] 5.2 Write a failing integration test for "Self reactivation stays allowed", then verify it passes
