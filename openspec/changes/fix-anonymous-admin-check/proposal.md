# Proposal: fix-anonymous-admin-check

## Why

An anonymous request to an administrator-only operation fails with an internal error instead of being rejected as unauthorized. The control panel shows this when it reads the prohibited word list without a signed-in administrator:

```
IllegalArgumentException: Invalid UUID string: anonymousUser
  at AccountRoles.isAdmin(AccountRoles.java:17)
  at ProhibitedWordAdminService.list()  [@RequiresAdmin]
```

`AccountRoles.isAdmin` parses `authentication.name` as a UUID. For an anonymous request that name is `anonymousUser`, so the parse throws, and the GraphQL layer returns `extensions.classification` `INTERNAL_ERROR`. The `authentication` capability requires `UNAUTHORIZED` for a protected GraphQL operation called without a token, so this response does not match the spec. The existing tests do not cover an anonymous call to an administrator-only operation.

## What Changes

- An anonymous call to any administrator-only operation (every operation marked `@RequiresAdmin`, including `prohibitedWords`, the prohibited word mutations and the catalog mutations) fails with `extensions.classification` `UNAUTHORIZED` and changes nothing.
- A signed-in account without the `ADMIN` role keeps failing with `extensions.classification` `FORBIDDEN`, as today.
- The admin check treats an authentication name that is not an account id as not an administrator, so it never throws for an unknown principal.
- No contract changes. The GraphQL schema is the same, and only the error classification of the anonymous case changes.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `admin-role`: the rule for administrator-only operations also covers anonymous calls, which fail with `UNAUTHORIZED`.

## Out of scope

- Signing in from the control panel. It is a separate change in `matchmap-control-panel`.
- Changing which operations are administrator-only.
- Granting or revoking the `ADMIN` role.
- Changing the `prohibitedWords` query itself, its data or its response shape.

## Depends on

- `authentication`: defines `UNAUTHORIZED` for protected operations called without a token.
- `admin-role`: defines the `ADMIN` role and `FORBIDDEN` for signed-in non-administrators.
- `prohibited-word-admin`: the operations that exposed the defect.
- `geo-catalog`: the catalog mutations that use the same check.

## Decisions

- An anonymous call (no token) to an administrator-only operation returns `UNAUTHORIZED`, as `authentication` defines for protected operations. A signed-in non-administrator keeps `FORBIDDEN`. Decided by the owner.
