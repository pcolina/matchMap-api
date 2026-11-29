# Design: fix-anonymous-admin-check

## Contract baseline

No contract changes. `contracts/graphql/` is not modified by this change, and the GraphQL schema stays the same. The only observable change is the `extensions.classification` of anonymous calls to administrator-only operations, which moves from `INTERNAL_ERROR` to `UNAUTHORIZED`.

Check for contract changes made meanwhile with `git log --oneline <baseline>..HEAD -- contracts/` before implementing.

## Cause

`@RequiresAdmin` is a meta-annotation (`account/RequiresAdmin.java`) with `@PreAuthorize("@accountRoles.isAdmin(authentication.name)")`. For an anonymous request `authentication.name` is `anonymousUser`. `AccountRoles.isAdmin` (`account/AccountRoles.java`) calls `UUID.fromString` on it, which throws `IllegalArgumentException`. Spring GraphQL reports unexpected exceptions as `INTERNAL_ERROR`.

The `me` operation (`AccountGraphqlController`) avoids this with `@PreAuthorize("isAuthenticated()")`. Its anonymous call already returns `UNAUTHORIZED` (`MeQueryIT.anonymousClientIsUnauthorized`).

## Decisions

1. Put `isAuthenticated()` in front of the admin check, in the annotation itself: `@PreAuthorize("isAuthenticated() and @accountRoles.isAdmin(authentication.name)")`. The SpEL `and` short-circuits, so an anonymous request is denied before `isAdmin` runs. This mirrors `me`, so the anonymous case gets the same `UNAUTHORIZED` classification. One change in `RequiresAdmin` covers every operation that uses it: the prohibited word operations, the catalog mutations and the catalog import.
2. Make `AccountRoles.isAdmin` return `false` when the name is not a UUID. A non-UUID name cannot be an account, so it is not an administrator. This is a second guard, so the check never throws for an unknown principal.
3. A signed-in account without the `ADMIN` role keeps `FORBIDDEN`. Nothing changes for it.

Nothing else changes: no new dependency, no migration, no change to `ProhibitedWordAdminService`, `ProhibitedWordGraphqlController` or the catalog services.

## Risk to verify

Whether a method-security denial from `isAuthenticated()` yields `UNAUTHORIZED` for a composed annotation such as `@RequiresAdmin` is not proven by the existing tests. The existing proof (`MeQueryIT`) covers only `@PreAuthorize("isAuthenticated()")` written directly on the method. The first failing test in the tasks must show the real classification for `prohibitedWords` before the fix is written. If the classification is not `UNAUTHORIZED`, this design is revisited before going on.

## Test plan

- Unit: `AccountRoles.isAdmin` returns `false` for `anonymousUser` and for any non-UUID name, and `true` only for an account with role `ADMIN`.
- Integration (Testcontainers, GraphQL over HTTP without a token): `prohibitedWords` returns `UNAUTHORIZED` with no data and no `INTERNAL_ERROR`; `createCountry` returns `UNAUTHORIZED` and no country row is created.
- Integration (signed in as `USER`): `prohibitedWords` returns `FORBIDDEN`, as before.
- Integration (signed in as `ADMIN`): `prohibitedWords` returns the list, as before.

## Out of scope

- Changing the error model or adding a resolver for admin errors.
- Changing which operations are administrator-only.
