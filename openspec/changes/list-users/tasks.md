# Tasks

Each task is one commit. Each task writes its failing test first, runs it and shows it failing, then writes the minimum code that makes it pass.

## 1. Contract

- [ ] 1.1 Test first: the schema exposes `users(page, pageSize)` returning `UserPage`, and `UserSummary` has no `passwordHash`, `googleSubject` or profile field. Run it and show it failing. Then add the types and the query to `contracts/graphql/account.graphqls` as in design.md.
- [ ] 1.2 Commit: `Add the users query to the account contract`.

## 2. Validation

- [ ] 2.1 Test first, unit `AccountPageServiceTest.pageBelowOneIsRejected`: `page` 0 fails with `VALIDATION_FAILED` and field `page`, and the repository is not called. Covers "Page below 1 is rejected". Run it and show it failing. Then add the check to the service.
- [ ] 2.2 Test first, unit `AccountPageServiceTest.pageSizeOutOfRangeIsRejected`: `pageSize` 0 and 101 each fail with `VALIDATION_FAILED` and field `pageSize`, and the repository is not called. Covers "Page size above 100 is rejected" and "Page size below 1 is rejected". Run it and show it failing. Then add the check.
- [ ] 2.3 Commit: `Validate the page and page size of the user list`.

## 3. Paging and order

- [ ] 3.1 Test first, unit `AccountPageServiceTest.pageIsBuiltFromRepositoryPage`: the service maps repository page `n` to `page` `n + 1`, with `totalItems`, `totalPages` and items in the given order. Run it and show it failing. Then add `AccountPageService.list(page, pageSize)` with `@RequiresAdmin`.
- [ ] 3.2 Test first, integration `UserListIT.administratorListsTheFirstPageWithTheDefaults`: 25 accounts, query without arguments, 20 items, `totalItems` 25, `totalPages` 2. Covers "Administrator lists the first page with the defaults". Run it and show it failing. Then add the `users` query mapping in `AccountGraphqlController`.
- [ ] 3.3 Test first, integration `UserListIT.administratorRequestsAPageOfAGivenSize`: 5 accounts, `page` 2 and `pageSize` 2 return the third and fourth accounts, `totalPages` 3. Covers "Administrator requests a page of a given size". Run it and show it failing.
- [ ] 3.4 Test first, integration `UserListIT.pagePastTheLastOneIsEmpty`: `page` 9 with 5 accounts returns empty `items` and `totalItems` 5. Covers "Page past the last one is empty". Run it and show it failing.
- [ ] 3.5 Test first, integration `UserListIT.pagesDoNotRepeatOrSkipAccounts`: reading every page in order with a fixed `pageSize` returns each account exactly once. Covers "Pages do not repeat or skip accounts". Run it and show it failing.
- [ ] 3.6 Commit: `Page through the registered accounts in a stable order`.

## 4. Fields and access

- [ ] 4.1 Test first, integration `UserListIT.listedAccountHasNoSecretOrProfileFields`: asking an item for `passwordHash`, `firstName` or `googleSubject` fails with `extensions.classification` `ValidationError`. Covers "Listed account has no secret or profile fields". Run it and show it failing.
- [ ] 4.2 Test first, integration `UserListIT.anonymousClientListsTheAccounts`: anonymous `users` returns `UNAUTHORIZED` and no data. Covers "Anonymous client lists the accounts". Run it and show it failing, or show that it already passes and why.
- [ ] 4.3 Test first, integration `UserListIT.signedInNonAdministratorListsTheAccounts`: a `USER` account gets `FORBIDDEN` and no data. Covers "Signed-in non-administrator lists the accounts". Run it and show the result.
- [ ] 4.4 Commit: `Expose the user list to administrators only`.

## 5. Verification

- [ ] 5.1 Run `.\gradlew.bat check` with `GITHUB_HEAD_REF=list-users` and show it passing.
- [ ] 5.2 Restart the local API with the new build (`docker compose -f infra/docker/docker-compose.yml up -d --build`), then confirm `/actuator/health` is UP and `users` answers for an administrator. Manual Bruno tests are done by the owner after this step.
