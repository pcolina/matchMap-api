# Spec Delta

## ADDED Requirements

### Requirement: Registered accounts start ACTIVE
An account created by the public `register` mutation SHALL have status `ACTIVE`. Registration SHALL NOT change any other rule of the `user-accounts` capability.

#### Scenario: Registered account is active
- **WHEN** a client registers with a valid email and password
- **THEN** the new account has status `ACTIVE`
