# admin-user-list Specification

## Purpose

Lets administrators page through the registered accounts, with validated page and page size, and only for the ADMIN role.

## Requirements

### Requirement: Administrators page through the accounts

An administrator SHALL be able to read the registered accounts one page at a time with the query `users`. The page is given by `page` (default 1) and `pageSize` (default 20). The response SHALL contain `items`, `page`, `pageSize`, `totalItems` and `totalPages`. The items SHALL be ordered by `createdAt` ascending and then by `id`.

#### Scenario: Administrator lists the first page with the defaults
- **WHEN** an administrator queries `users` without arguments and there are 25 accounts
- **THEN** the response contains the first 20 accounts in order, with `page` 1, `pageSize` 20, `totalItems` 25 and `totalPages` 2

#### Scenario: Administrator requests a page of a given size
- **WHEN** an administrator queries `users` with `page` 2 and `pageSize` 2 and there are 5 accounts
- **THEN** the response contains the third and fourth accounts in order, with `totalPages` 3

#### Scenario: Page past the last one is empty
- **WHEN** an administrator queries `users` with `page` 9 and there are 5 accounts
- **THEN** the response contains an empty `items` list and `totalItems` 5

#### Scenario: Pages do not repeat or skip accounts
- **WHEN** an administrator reads every page in order with a fixed `pageSize`
- **THEN** each account appears exactly once across the pages

### Requirement: Page and page size are validated

`page` SHALL be at least 1. `pageSize` SHALL be between 1 and 100 inclusive. A value outside those limits SHALL fail with `extensions.code` `VALIDATION_FAILED` and `extensions.field` set to the offending argument, and no account SHALL be read.

#### Scenario: Page below 1 is rejected
- **WHEN** an administrator queries `users` with `page` 0
- **THEN** the request fails with `extensions.code` `VALIDATION_FAILED` and `extensions.field` `page`

#### Scenario: Page size above 100 is rejected
- **WHEN** an administrator queries `users` with `pageSize` 101
- **THEN** the request fails with `extensions.code` `VALIDATION_FAILED` and `extensions.field` `pageSize`

#### Scenario: Page size below 1 is rejected
- **WHEN** an administrator queries `users` with `pageSize` 0
- **THEN** the request fails with `extensions.code` `VALIDATION_FAILED` and `extensions.field` `pageSize`

### Requirement: Listed accounts expose only their identity fields

Each item SHALL contain `id`, `email`, `username`, `role`, `status` and `createdAt`. An item SHALL NOT expose the password hash, the Google subject or the profile fields.

#### Scenario: Listed account has no secret or profile fields
- **WHEN** an administrator queries `users` for `passwordHash`, `firstName` or `googleSubject` on an item
- **THEN** the request fails with `extensions.classification` `ValidationError`

#### Scenario: Listed account shows its status
- **WHEN** an administrator queries `users` for `status` on an item
- **THEN** the item contains the account's status: `NEW`, `ACTIVE` or `INACTIVE`

### Requirement: Only administrators list the accounts

The query `users` SHALL require the role `ADMIN`. An anonymous request SHALL fail with `extensions.classification` `UNAUTHORIZED`, and a signed-in account without role `ADMIN` SHALL fail with `extensions.classification` `FORBIDDEN`. Both SHALL return no data.

#### Scenario: Anonymous client lists the accounts
- **WHEN** an anonymous client queries `users`
- **THEN** the response has an error whose `extensions.classification` is `UNAUTHORIZED` and no `users` data

#### Scenario: Signed-in non-administrator lists the accounts
- **WHEN** a signed-in account without role `ADMIN` queries `users`
- **THEN** the response has an error whose `extensions.classification` is `FORBIDDEN` and no `users` data
