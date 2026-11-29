# Spec Delta

## REMOVED Requirements

### Requirement: Administrators deactivate a word

**Reason**: Activating and deactivating a word is an edit of the record, so it is covered by the edit requirement. The rule that a word SHALL NOT be deleted is also removed, because deletion is now allowed.

**Migration**: Clients call `updateProhibitedWord` with the `active` field instead of `setProhibitedWordActive`. Clients that need to remove a word call `deleteProhibitedWord`.

## ADDED Requirements

### Requirement: Administrators edit a word

An administrator SHALL be able to change the word, category, language and active flag of an existing prohibited word. An edited word SHALL follow the creation rules: the text and language are validated, the normalized form is recomputed from the text, and a word whose normalized form and category belong to another word SHALL be rejected. An inactive word SHALL NOT block usernames.

#### Scenario: Administrator edits the text of a word
- **WHEN** an administrator changes the word with id `X` from `Example` to `Sample`, keeping its category and language
- **THEN** the stored word is `Sample`, its normalized form is recomputed, and the id is unchanged

#### Scenario: Administrator deactivates a word by editing it
- **WHEN** an administrator sets the active flag of an active word to false
- **THEN** the word is still stored with the active flag unset
- **AND** a username containing it is no longer blocked

#### Scenario: Administrator reactivates a word by editing it
- **WHEN** an administrator sets the active flag of an inactive word to true
- **THEN** the word is stored with the active flag set
- **AND** a username containing it is blocked again

#### Scenario: Edit that duplicates another word is rejected
- **WHEN** an administrator edits a word so that its normalized form and category equal those of another word
- **THEN** the request fails with `extensions.code` `DUPLICATE_WORD`
- **AND** the stored word is unchanged and the error message does not contain the word

#### Scenario: Concurrent edit that duplicates another word is rejected
- **WHEN** two edits make the same normalized form and category, and the second write is refused by the database
- **THEN** the second request fails with `extensions.code` `DUPLICATE_WORD`
- **AND** the stored word keeps the values it had before the second edit

#### Scenario: Edit with an invalid word is rejected
- **WHEN** an administrator edits a word to a text that is blank or longer than 100 characters, or to a language outside 2 to 5 characters
- **THEN** the request fails with `extensions.code` `VALIDATION_FAILED` and `extensions.field` set to `word` or `language`
- **AND** the stored word is unchanged

#### Scenario: Edit of an unknown word id is rejected
- **WHEN** an administrator edits an id that does not exist
- **THEN** the request fails with `extensions.code` `VALIDATION_FAILED` and `extensions.field` `id`

### Requirement: Administrators delete a word

An administrator SHALL be able to delete a prohibited word. The row SHALL be removed from storage, and a deleted word SHALL NOT block usernames.

#### Scenario: Administrator deletes a word
- **WHEN** an administrator deletes the word with id `X`
- **THEN** the word is no longer returned by the list and no row with that id remains
- **AND** a username that contained it is no longer blocked

#### Scenario: Delete of an unknown word id is rejected
- **WHEN** an administrator deletes an id that does not exist
- **THEN** the request fails with `extensions.code` `VALIDATION_FAILED` and `extensions.field` `id`
- **AND** no row is removed

### Requirement: Edited and deleted words apply at once

After each edit or delete the word lists SHALL be reloaded, so the change applies to the next username check without waiting for the scheduled reload.

#### Scenario: Edited word applies at once
- **WHEN** an administrator edits a word to a new text and a username containing the new text is checked
- **THEN** the username is blocked at once

#### Scenario: Deleted word applies at once
- **WHEN** an administrator deletes a word and a username containing it is checked
- **THEN** the username is not blocked

## MODIFIED Requirements

### Requirement: Only administrators manage the list

Every operation of this capability SHALL require the ADMIN role. A request from another account SHALL be rejected with `extensions.classification` `FORBIDDEN` and SHALL change nothing.

#### Scenario: Only administrators manage the list
- **WHEN** an account without the ADMIN role creates, lists, edits or deletes a word
- **THEN** the request is rejected with `extensions.classification` `FORBIDDEN`
