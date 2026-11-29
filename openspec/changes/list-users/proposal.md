# Proposal

## Why

Administrators have no way to see the accounts registered in the API. The control panel and the manual tests need a list of users, and a list of every user in one response does not scale. The list must be paginated, with the page and its size chosen by the caller within limits the API enforces.

## What Changes

- New query `users(page: Int = 1, pageSize: Int = 20): UserPage!`, for administrators only, marked with the existing `@RequiresAdmin`.
- `page` must be at least 1. `pageSize` must be between 1 and 100. Anything outside those limits fails with `extensions.code` `VALIDATION_FAILED` and `extensions.field` set to `page` or `pageSize`, and no data is read.
- A page is returned with `items`, `page`, `pageSize`, `totalItems` and `totalPages`. A page past the last one returns an empty `items` list, not an error.
- Each item has `id`, `email`, `username`, `role` and `createdAt`. The password hash, the Google subject and the profile fields are never returned.
- Order is stable: `createdAt` ascending, then `id`, so consecutive pages never repeat or skip an account when they are read in order.
- Anonymous calls fail with `UNAUTHORIZED` and signed-in non-administrators with `FORBIDDEN`, as already defined by `admin-role` and `authentication`.

## Capabilities

### New Capabilities

- `admin-user-list`: administrators page through the registered accounts with validated limits.

### Modified Capabilities

None.

## Out of scope

- Searching, filtering or sorting by any field other than the fixed order above.
- Changing, disabling or deleting accounts from this query.
- Showing profile fields (name, nationality, subscription) in the list.
- Any change to the `me` query or to the `User` type.
- Any UI. The API is tested from Bruno.

## Depends on

- `admin-role`: defines the `ADMIN` role and the `@RequiresAdmin` rule.
- `authentication`: defines `UNAUTHORIZED` for calls without a token.
- `user-accounts`: defines the account fields that are listed.
- `fix-anonymous-admin-check`: its code is included in this branch (commits `e471ade` and `2ef1a2f`), because the anonymous case of `users` depends on it. The fix change is archived on its own branch and its pull request is not merged yet.
