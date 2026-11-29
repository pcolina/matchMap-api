# Design

Contract baseline for the Definition of Done check: the commit that proposes this change, recorded when it is committed.

## Context

The prohibited word administration of `prohibited-word-admin` offers create, list and `setProhibitedWordActive`. The service in `moderation` already validates words, checks duplicates with `exists(normalized, category)`, and reloads `WordCache` after each write. The table `prohibited_word` has the unique constraint `(normalized, category)` and no table references it.

## Goals / Non-Goals

**Goals:**
- Edit every editable field of a word through one mutation, with the same rules as creation.
- Delete a word physically through one mutation.

**Non-Goals:**
- Audit history of edits or deletes.
- Bulk operations.
- Changes to the list query or to the `ProhibitedWord` type fields.

## Decisions

- **Contract.** In `contracts/graphql/moderation.graphqls`, remove `setProhibitedWordActive`. Add `updateProhibitedWord(id: ID!, word: String!, category: ProhibitedCategory!, language: String!, active: Boolean!): ProhibitedWord!`. Every argument is required, so an edit always sends the full record and no partial-update rules are needed. Add `deleteProhibitedWord(id: ID!): Boolean!`, which returns `true` when the row is removed.
- **Shared validation.** The word and language checks of `create` move into one private method used by both `create` and `update`, so the rules cannot drift apart.
- **Normalized form.** On update the normalized form is recomputed with `CandidateNormalizer.normalize`, as on create.
- **Duplicates on update.** The duplicate check excludes the word being edited: a word that keeps its own normalized form and category is not a duplicate. The check uses a new repository method `existsOther(normalized, category, id)`. Duplicates return `DUPLICATE_WORD` with no word in the message, as on create.
- **Failed edits restore the previous values.** The update runs in one transaction. If it fails for any reason, the transaction rolls back and the stored word keeps the values it had before the edit. A unique-constraint violation raised by a concurrent edit is caught and mapped to `DUPLICATE_WORD`, so a race gives the same answer as the check.
- **Unknown ids.** Edit and delete of an id that does not exist fail with `VALIDATION_FAILED` and field `id`, as `setProhibitedWordActive` does today.
- **Physical delete.** The delete runs `DELETE FROM prohibited_word WHERE id = ?`. No migration is needed: the table has no dependent rows.
- **Reload.** Edit and delete call `WordCache.reload()` after the write, as create does.
- **Access.** Both new operations carry `@RequiresAdmin`.

## Risks / Trade-offs

- **Breaking change.** Removing `setProhibitedWordActive` breaks any client that calls it, including the control panel. Clients must move to `updateProhibitedWord` in the same release. This is listed in the proposal.
- **Irreversible delete.** A physical delete cannot be undone. Accepted because the owner asked for it; the audit history is out of scope.
- **Duplicate race.** Two concurrent edits can pass the existence check at the same time. The unique constraint rejects the second write; that rejection is mapped to `DUPLICATE_WORD` and the transaction rolls back, so the stored word keeps its previous values.

## Open Questions

None.
