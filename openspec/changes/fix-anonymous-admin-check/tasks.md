# Tasks: fix-anonymous-admin-check

Each task is one commit. Each task writes its failing test first, runs it and shows it failing, then writes the minimum code that makes it pass.

## 1. Admin check does not throw for a non-UUID name

- [x] 1.1 Test `AccountRolesTest.returnsFalseForAnonymousUser`: `isAdmin("anonymousUser")` returns `false` and does not throw. Run it and show it failing with `IllegalArgumentException`.
- [x] 1.2 Test `AccountRolesTest.returnsFalseForAnyNonUuidName` and `AccountRolesTest.returnsTrueOnlyForAdminAccount`: `isAdmin` is `false` for a non-UUID name, `true` for an account with role `ADMIN`, and `false` for an account with role `USER`. Then change `AccountRoles.isAdmin` to return `false` when the name is not a UUID.
- [ ] 1.3 Commit: `Return false from the admin check for non-UUID names`.

## 2. Anonymous calls to administrator-only operations are unauthorized

- [ ] 2.1 Test `AnonymousAdminIT.anonymousProhibitedWordsIsUnauthorized` (scenario «Anonymous client reads the prohibited words»): without a token, `{ prohibitedWords { id word } }` returns `extensions.classification` `UNAUTHORIZED`, with no `INTERNAL_ERROR` and no `prohibitedWords` data. Run it and show it failing with `INTERNAL_ERROR`. This test also checks the design's risk: the classification must be `UNAUTHORIZED`.
- [ ] 2.2 Test `AnonymousAdminIT.anonymousCatalogChangeIsUnauthorized` (scenario «Anonymous client changes the catalog»): without a token, `createCountry` returns `UNAUTHORIZED`, and the `country` table has the same number of rows before and after. Run it and show it failing.
- [ ] 2.3 Change `RequiresAdmin` to `@PreAuthorize("isAuthenticated() and @accountRoles.isAdmin(authentication.name)")`, as in the design. Run both tests and show them passing.
- [ ] 2.4 Commit: `Reject anonymous calls to administrator-only operations as unauthorized`.

## 3. Signed-in accounts keep their current outcome

- [ ] 3.1 Test `AnonymousAdminIT.signedInUserProhibitedWordsIsForbidden` (scenario «Signed-in non-administrator reads the prohibited words»): with a token for a `USER` account, `prohibitedWords` returns `FORBIDDEN` and no data.
- [ ] 3.2 Test `AnonymousAdminIT.signedInAdminListsProhibitedWords`: with a token for an `ADMIN` account, `prohibitedWords` returns the list, as before. These tests pass before any change, because they describe behaviour that must not change. Run them to confirm they pass after task 2.3.
- [ ] 3.3 Commit: `Cover the signed-in outcomes of administrator-only operations`.

## 4. Verification

- [ ] 4.1 Run `.\gradlew.bat check` (format, lint, tests, coverage) and show it passing. Coverage thresholds stay as they are.
- [ ] 4.2 Repeat the anonymous `prohibitedWords` query against the local API after restarting it with the new build, and confirm `UNAUTHORIZED`. Restarting the local API is an action the owner must approve first.
