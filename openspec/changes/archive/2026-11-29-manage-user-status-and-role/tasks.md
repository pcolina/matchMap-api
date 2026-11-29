# Tasks

## 1. Status column and contract

- [x] 1.1 Write a failing integration test that an existing account reads status `ACTIVE` after migration `V11`, then add `V11__add_user_status.sql` with the column, default `ACTIVE` and the check constraint, and verify the test passes
- [x] 1.2 Add `UserStatus`, `status` on `UserSummary`, `CreateUserInput`, `UpdateUserInput`, `CreatedUser`, `createUser` and `updateUser` to `contracts/graphql/account.graphqls`, and verify a schema test lists them

## 2. Role rule per operation

- [x] 2.1 Write a failing test that every GraphQL operation declares a role rule, then add the rule declaration and the default deny and verify the test passes (scenario "Operation without a declared rule")
- [x] 2.2 Write failing integration tests for "User calls a MatchMap operation", "Administrator calls a MatchMap operation" and "User calls an administration operation", then implement the per-request check that reads role and status from the database and verify they pass
- [x] 2.3 Write a failing integration test for "Any signed-in role reads its own account" on `me`, then verify it passes
- [x] 2.4 Write a failing integration test for "Role change applies without a new sign-in", then verify it passes
- [x] 2.5 Write a failing integration test for "Deactivation applies to a valid token" (UNAUTHORIZED), then verify it passes

## 3. Registration and listing

- [x] 3.1 Write a failing test that a registered account has status `ACTIVE`, then set it in registration and verify the test passes (scenario "Registered account is active")
- [x] 3.2 Write a failing test that `users` items contain `status`, then map it in `UserSummary` and verify the test passes (scenario "Listed account shows its status")
- [x] 3.3 Update the tests of "Only administrators list the accounts" to use the role `ADMIN` and verify that the `USER` scenario returns FORBIDDEN

## 4. Create user

- [x] 4.1 Write a failing service test that the generated temporary password meets the password policy in 50 generated samples, then implement the generator and verify the test passes
- [x] 4.2 Write failing integration tests for "Administrator creates a user", "Email already in use" and "Invalid email", then implement `createUser` with the `ADMIN` rule and verify they pass
- [x] 4.3 Write a failing integration test for "Non-administrator creates an account" (FORBIDDEN, no row), then verify it passes
- [x] 4.4 Write a failing integration test for "Created user can sign in with the temporary password", then verify it passes once sign-in rules are in place (task 5)

## 5. Update user

- [x] 5.1 Write failing integration tests for "Administrator changes the role", "Administrator deactivates an account", "Administrator reactivates an account" and "Personal data is not editable", then implement `updateUser` with the `ADMIN` rule and verify they pass
- [x] 5.2 Write failing integration tests for "Status NEW cannot be assigned", "Empty update", "Unknown account" and "Non-administrator updates an account", then implement the validation and verify they pass
- [x] 5.3 Write a failing integration test for "Deactivated account cannot refresh" that a refresh token issued before deactivation is revoked when status becomes `INACTIVE`, then implement the revocation and verify the test passes
- [x] 5.4 Write a failing schema test for "No delete operation exists", then verify it passes

## 6. Sign-in rules

- [x] 6.1 Write failing tests for "Inactive account cannot sign in" and "Administrator cannot sign in from mobile", then implement the refusal with `invalid_credentials` and verify they pass
- [x] 6.2 Write failing tests for "Administrator signs in from web" and "New user signs in with the temporary password", then verify they pass
- [x] 6.3 Write a failing test that a refused sign-in returns the same body as a wrong password, then verify it passes

## 7. Role of the accounts and existing catalog rules

- [x] 7.1 Write failing tests for "Administrator-created account has the role it was given" and "Administrator grants the ADMIN role", then implement the role choice on creation and in `updateUser` and verify they pass
- [x] 7.2 Verify that "New account gets the default role" still passes
- [x] 7.3 Update the tests of "Catalog changes require an administration role", "Only administrators change the catalog" and "Only administrators manage the list" to use a role other than `USER`, add the `USER` scenario for each, and verify they pass
