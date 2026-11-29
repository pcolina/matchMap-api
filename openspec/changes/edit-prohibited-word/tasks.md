# Tasks

Every task follows TDD: write the failing test first, run it and show it failing, write the minimum code that makes it pass, then refactor. Each task is one commit with `Task: <id>` in the body.

## 1. Contract

- [x] 1.1 Test: the schema has the mutations `updateProhibitedWord` and `deleteProhibitedWord`, and does not have `setProhibitedWordActive`. Then update `contracts/graphql/moderation.graphqls`.

## 2. Editing words

- [ ] 2.1 Test: an administrator changes the text of a word, the id is unchanged and the normalized form is recomputed. Covers "Administrator edits the text of a word". Then add the `update` operation with the service and repository method.
- [ ] 2.2 Test: an administrator sets the active flag of a word to false, the row is kept and a matching username is no longer blocked. Covers "Administrator deactivates a word by editing it". Then add the flag to the update.
- [ ] 2.3 Test: an administrator sets the active flag of an inactive word to true, and a matching username is blocked again. Covers "Administrator reactivates a word by editing it". Then make the update apply the flag.
- [ ] 2.4 Test: an edit that makes the normalized form and category equal to another word is rejected with `DUPLICATE_WORD`, the row is unchanged and the message does not contain the word. Covers "Edit that duplicates another word is rejected". Then add `existsOther` excluding the edited id. Test first: a database unique-constraint violation during an update is mapped to `DUPLICATE_WORD` and the row keeps its previous values. Covers "Concurrent edit that duplicates another word is rejected". Then add the transaction and the mapping.
- [ ] 2.5 Test: an edit with a blank or over-long word, or a language outside 2 to 5 characters, fails with `VALIDATION_FAILED` and the matching field, and the row is unchanged. Covers "Edit with an invalid word is rejected". Then move the create validation into a shared method used by `update`.
- [ ] 2.6 Test: an edit of an unknown id fails with `VALIDATION_FAILED` and field `id`. Covers "Edit of an unknown word id is rejected". Then add the existence check to `update`.
- [ ] 2.7 Test: an edited word blocks a username with its new text at once, with no wait for the scheduled reload. Covers "Edited word applies at once". Then reload the cache after each edit.

## 3. Deleting words

- [ ] 3.1 Test: an administrator deletes a word, the row is removed, the word is no longer listed and a username that contained it is not blocked. Covers "Administrator deletes a word". Then add the `delete` operation.
- [ ] 3.2 Test: a delete of an unknown id fails with `VALIDATION_FAILED` and field `id`, and no row is removed. Covers "Delete of an unknown word id is rejected". Then add the existence check to `delete`.
- [ ] 3.3 Test: a deleted word stops blocking usernames at once. Covers "Deleted word applies at once". Then reload the cache after each delete.

## 4. Removing deactivation

- [ ] 4.1 Test: the old deactivation tests of `setProhibitedWordActive` are rewritten to call `updateProhibitedWord`, and they fail. Then remove `setProhibitedWordActive` from the controller, the service and the tests.

## 5. Access

- [ ] 5.1 Test: an account without the ADMIN role cannot create, list, edit or delete a word, gets `FORBIDDEN`, and nothing changes. Covers "Only administrators manage the list". Then add `@RequiresAdmin` to `update` and `delete`.

## 6. Scenarios

- [ ] 6.1 Test: every scenario of `prohibited-word-admin` is named by a test with `@DisplayName`, checked by `ProhibitedWordScenarioCoverageIT`. Then fix any scenario without a test.
