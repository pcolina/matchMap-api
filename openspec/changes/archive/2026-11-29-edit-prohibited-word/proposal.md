# Proposal

Issue: none. The repository owner asked for this change directly.

## Why

The prohibited word list is maintained by administrators. Today a word can only be created, and its only other change is an active flag that turns it off. Editing a word's text, category or language means deleting it or writing to the database, and a wrong entry cannot be removed. Activating and deactivating a word is just an edit of the record, so it does not need its own operation.

## What Changes

- **BREAKING**: the mutation `setProhibitedWordActive` is removed. Its job moves into the edit operation.
- Administrators edit a prohibited word with `updateProhibitedWord`. The editable fields are the word, the category, the language and the active flag. The same validation as creation applies to the word and the language. A word whose normalized form and category already belong to another word is rejected with `DUPLICATE_WORD`. The word cache is reloaded after each successful edit.
- Administrators delete a prohibited word with `deleteProhibitedWord`. The row is physically deleted. Deleting a word that does not exist fails with `VALIDATION_FAILED` and field `id`.
- The rule "words are never deleted" in `prohibited-word-admin` is replaced by the delete rule.
- The `active` field of `ProhibitedWord` stays as it is, so the list still shows which words block usernames.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `prohibited-word-admin`: the deactivate requirement and the no-delete rule are replaced by requirements to edit and delete words. Creation, duplicate rejection, validation, cache reload, listing and the ADMIN role are unchanged.

## Out of scope

- The reserved word list (`reserved_word`).
- Pagination of the list.
- Changes to the control panel, which lives in `matchmap-control-panel`.
- Bulk operations (edit or delete several words at once).
- Keeping an audit history of edits or deletes.
- Changes to the username matching rules in `username-moderation`.

## Depends on

- `prohibited-word-admin` (archived 2026-11-28): the operations, errors and table this change edits.
- `admin-role`: the ADMIN role that restricts these operations.
- `username-moderation`: the normalizer and the tables.

## Open points

None.

## Impact

- Contracts: `contracts/graphql/moderation.graphqls` removes `setProhibitedWordActive` and adds `updateProhibitedWord` and `deleteProhibitedWord`. This is a breaking change for any client that calls `setProhibitedWordActive`, including the control panel.
- Database: no migration. The table `prohibited_word` is not referenced by any other table.
- Code: the service, the repository and the GraphQL controller in the `moderation` package.
- Dependencies: none.
