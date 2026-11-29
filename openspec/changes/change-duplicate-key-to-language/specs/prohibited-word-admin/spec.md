## MODIFIED Requirements

### Requirement: Duplicate words are rejected

A word whose normalized form and language already exist on another word SHALL be rejected with `extensions.code` `DUPLICATE_WORD`, whatever its category. The category SHALL NOT take part in the duplicate check. The rejection SHALL add no row and SHALL NOT return the word in the error message. The same word in another language SHALL be accepted.

#### Scenario: Duplicate word is rejected
- **WHEN** an administrator creates a word whose normalized form and language already exist
- **THEN** the request fails with `extensions.code` `DUPLICATE_WORD`
- **AND** no row is added and the error message does not contain the word

#### Scenario: Same word in another category of the same language is rejected
- **WHEN** an administrator creates the word `Ejemplo` in language `es` with category `SEXUAL`, and the word `Ejemplo` already exists in language `es` with category `HATE`
- **THEN** the request fails with `extensions.code` `DUPLICATE_WORD`
- **AND** no row is added

#### Scenario: Same word in another language is accepted
- **WHEN** an administrator creates the word `Ejemplo` in language `es` with category `HATE`, and the word `Ejemplo` already exists in language `en` with category `HATE`
- **THEN** the word is stored and the request succeeds
- **AND** both words remain in the list

### Requirement: Administrators edit a word

An administrator SHALL be able to change the word, category, language and active flag of an existing prohibited word. An edited word SHALL follow the creation rules: the text and language are validated, the normalized form is recomputed from the text, and a word whose normalized form and language belong to another word SHALL be rejected. An inactive word SHALL NOT block usernames.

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
- **WHEN** an administrator edits a word so that its normalized form and language equal those of another word
- **THEN** the request fails with `extensions.code` `DUPLICATE_WORD`
- **AND** the stored word is unchanged and the error message does not contain the word

#### Scenario: Concurrent edit that duplicates another word is rejected
- **WHEN** two edits make the same normalized form and language, and the second write is refused by the database
- **THEN** the second request fails with `extensions.code` `DUPLICATE_WORD`
- **AND** the stored word keeps the values it had before the second edit

#### Scenario: Edit with an invalid word is rejected
- **WHEN** an administrator edits a word to a text that is blank or longer than 100 characters, or to a language outside 2 to 5 characters
- **THEN** the request fails with `extensions.code` `VALIDATION_FAILED` and `extensions.field` set to `word` or `language`
- **AND** the stored word is unchanged

#### Scenario: Edit of an unknown word id is rejected
- **WHEN** an administrator edits an id that does not exist
- **THEN** the request fails with `extensions.code` `VALIDATION_FAILED` and `extensions.field` `id`
