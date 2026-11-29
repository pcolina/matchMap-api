# Spec Delta

## MODIFIED Requirements

### Requirement: Only administrators change the catalog

Countries and cities SHALL be created, retired and merged only through the API, by an account whose role is not `USER`. No account with role `USER` SHALL change the catalog.

#### Scenario: Non-admin cannot change the catalog
- **WHEN** a signed-in account with role `USER` sends a mutation that creates, retires or merges a country or a city
- **THEN** the API rejects the operation and changes nothing
