# Spec Delta

## MODIFIED Requirements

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
