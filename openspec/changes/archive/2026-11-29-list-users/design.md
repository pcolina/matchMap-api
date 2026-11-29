# Design

## Context

See proposal.md - Why. The `account` module already owns the `User` type, the `me` query and the `UserAccountRepository` (Spring Data JPA). Administrator-only operations in this codebase use `@RequiresAdmin` on a service method (`CatalogAdminService`, `ProhibitedWordAdminService`). Validation errors use the module exception with `VALIDATION_FAILED` and a field, as `AccountException` already does.

## Goals / Non-Goals

**Goals**
- A paginated, administrator-only list of accounts with validated limits.
- A response shape that cannot expose secrets, because the listed type has only identity fields.

**Non-Goals**
- No change to `User`, to `me`, to the registration flow or to any migration. The table `user_account` is read as it is.
- No search, filter or sort other than the fixed order.

## Contract

Schema-first, in `contracts/graphql/account.graphqls`:

```graphql
type UserSummary {
  id: ID!
  email: String!
  username: String!
  role: UserRole!
  createdAt: String!
}

type UserPage {
  items: [UserSummary!]!
  page: Int!
  pageSize: Int!
  totalItems: Int!
  totalPages: Int!
}

extend type Query {
  users(page: Int = 1, pageSize: Int = 20): UserPage!
}
```

A separate `UserSummary` type, not the existing `User`, is what keeps `passwordHash`, `googleSubject` and the profile fields out of the list. Asking for them fails at validation, because the field does not exist on the type. `createdAt` is a `String` like on `User`, so the format stays the same.

## Decisions

- **Paging in the database.** `UserAccountRepository` extends `JpaRepository`, so the list uses `findAll(PageRequest.of(page - 1, pageSize, Sort.by("createdAt").ascending().and(Sort.by("id"))))`. The total comes from the same `Page`. Alternative considered: load all accounts and slice them in memory. Rejected: it reads the whole table for every page, which is what paging is meant to avoid.
- **Validation in the service, before any read.** `page < 1` fails with `VALIDATION_FAILED` and field `page`. `pageSize` outside 1 to 100 fails with field `pageSize`. The check runs before the repository is called, so a rejected request reads nothing. Alternative considered: a schema-level constraint. Rejected: the GraphQL schema has no range constraint built in, and a service check gives the same error shape as the rest of the module.
- **Order is part of the contract.** `createdAt` then `id` makes the order total, so two accounts created in the same instant still have a fixed position and pages do not repeat or skip.
- **Admin rule reused.** The service method carries `@RequiresAdmin`. `isAuthenticated()` is already in that annotation, so an anonymous call returns `UNAUTHORIZED` and a non-admin gets `FORBIDDEN`, as `admin-role` defines.
- **Totals as `Int`.** `totalItems` and `totalPages` are `Int`. The number of registered accounts is far below the `Int` limit for this MVP.

## Risks / Trade-offs

- [Risk] A deep page on a large table is slower with offset paging. → Mitigation: the page size is capped at 100, and cursor paging can replace offsets in a later change if the table grows.
- [Risk] A page that changes between two requests (a new account is created) can show an account twice or skip one. → Mitigation: the fixed order makes new accounts appear at the end, which is the normal behaviour of offset paging; the spec requires no repeats only when the list is read in order without changes.
- [Risk] The list exposes email addresses to administrators. → Mitigation: the query is administrator-only, and the email is the identity that administrators need to recognise an account.

## Migration Plan

No migration. Deploy with the code. Rollback is removing the query from the schema and the service.

## Open Questions

None.
