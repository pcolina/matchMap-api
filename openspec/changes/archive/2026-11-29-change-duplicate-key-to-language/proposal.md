# Proposal

## Why

The agreed rule for duplicate prohibited words is the normalized word plus the language, not the normalized word plus the category. The control panel follows the agreed rule, but the API still rejects a word that is allowed. For example, "Ejemplo" in `es` with category `HATE` is blocked when "Ejemplo" already exists in `en` with category `HATE`. The API must accept it, so the panel shows the correct result instead of a duplicate toast.

## What Changes

- **BREAKING** for duplicate detection: a word is a duplicate when another word has the same normalized form and the same language, whatever its category. The category no longer takes part in the duplicate check.
- Creating a word (`createProhibitedWord`) and editing a word (`updateProhibitedWord`) both apply the new rule. Both return `DUPLICATE_WORD`, with no word in the message, as before.
- A new Flyway migration replaces the unique constraint `uk_prohibited_word_normalized_category` on `prohibited_word` with a unique constraint on `(normalized, language)`. The applied migration V4 is not edited.
- Before the constraint is created, the migration fails if existing rows already share a normalized form and language. No row is changed or deleted by the migration.
- The GraphQL contract shape does not change. Only the meaning of `DUPLICATE_WORD` changes, so `contracts/graphql/moderation.graphqls` is updated only if its documentation describes the old key.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `prohibited-word-admin`: the requirement "Duplicate words are rejected" and the edit scenarios that name duplicates change from normalized word plus category to normalized word plus language.

## Impact

- Code: `ProhibitedWordAdminService` (create and update checks), `ProhibitedWordRepository` (`exists`, `existsOther`), and the duplicate scenarios in the moderation tests.
- Database: new migration `V10__prohibited_word_unique_by_language.sql` with the constraint change. The local development database has 5 rows and no collision. The production data is not visible from here, so the migration must be checked there before it is deployed.
- Contracts: no shape change. Clients (control panel) need no change in their calls, but they see `DUPLICATE_WORD` for a different set of words.
- Out of scope:
  - The `reserved_word` table has the same key (normalized plus category). It is not a prohibited word and is not changed.
  - Renaming or removing the `setProhibitedWordActive` breaking change already merged in #59.
  - The stale Purpose text of `prohibited-word-admin`, which still says "deactivate".
  - Any change to how usernames are checked against the cache.
- Depends on: `prohibited-word-admin` (main spec, as archived in `2026-11-29-edit-prohibited-word`).
