# Spec Delta

## MODIFIED Requirements

### Requirement: Listed accounts expose only their identity fields

Each item SHALL contain `id`, `email`, `username`, `role`, `status` and `createdAt`. An item SHALL NOT expose the password hash, the Google subject or the profile fields.

#### Scenario: Listed account has no secret or profile fields
- **WHEN** an administrator queries `users` for `passwordHash`, `firstName` or `googleSubject` on an item
- **THEN** the request fails with `extensions.classification` `ValidationError`

#### Scenario: Listed account shows its status
- **WHEN** an administrator queries `users` for `status` on an item
- **THEN** the item contains the account's status: `ACTIVE` or `INACTIVE`
