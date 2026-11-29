# Spec Delta

## MODIFIED Requirements

### Requirement: Only administrators manage the list

Every operation of this capability SHALL require an account whose role is not `USER`. A request from an account with role `USER` SHALL be rejected with `extensions.classification` `FORBIDDEN` and SHALL change nothing.

#### Scenario: Only administrators manage the list
- **WHEN** an account with role `USER` creates, lists, edits or deletes a word
- **THEN** the request is rejected with `extensions.classification` `FORBIDDEN`
