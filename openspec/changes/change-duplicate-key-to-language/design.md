# Design

## Context

See proposal.md - Why. Today a prohibited word is a duplicate when its normalized form and category already exist. The database enforces the same key with the unique constraint `uk_prohibited_word_normalized_category` on `prohibited_word (normalized, category)`, created by V4. The service checks it in `create` (`exists`) and `update` (`existsOther`), and a unique violation during an update is mapped to `DUPLICATE_WORD`. The agreed rule is normalized form plus language. The `reserved_word` table keeps its own key and is not touched.

## Goals / Non-Goals

**Goals**
- A duplicate is the same normalized form in the same language, whatever the category.
- The application check and the database constraint enforce the same key, so a race gives the same answer.
- Create and update behave the same way.

**Non-Goals**
- No change to `reserved_word`, to the cache, to the username check, or to the GraphQL shape.
- No change to the applied migration V4.

## Decisions

- **Key is (normalized, language).** The new unique constraint `uk_prohibited_word_normalized_language` on `(normalized, language)` is added in a new migration `V10__prohibited_word_unique_by_language.sql`, which drops `uk_prohibited_word_normalized_category` first. Alternative considered: keep the old constraint and add a second one. Rejected: then the database would still refuse rows the agreed rule accepts, and the rule would be enforced in two places with different answers.
- **Application checks use the same key.** `ProhibitedWordRepository.exists(normalized, language)` and `existsOther(normalized, language, id)` replace the category-based queries. The service passes `language` where it passed `category`. The `category` argument is removed from these two methods, so a future caller cannot reintroduce the old key by mistake. Alternative considered: keep the category parameter and ignore it. Rejected because it hides the rule.
- **Error code and message unchanged.** `DUPLICATE_WORD` with no word in the message, as the spec already requires. The panel does not need a new code.
- **Migration fails on existing collisions.** Adding the new constraint fails if existing rows already share a normalized form and language. The migration does not delete or change rows. Alternative considered: a migration that merges or deletes duplicates. Rejected: it would destroy data without the owner's decision. The local development database has 5 rows and no collision (checked). Production data is not visible from this repository and must be checked before deployment, see Migration Plan.
- **Test order.** The unit test for the concurrent mapping stays as it is, because the mapping does not depend on the key. The integration tests move to the new key.

## Risks / Trade-offs

- [Risk] Existing data in production has the same normalized form in one language under two categories, so V10 fails and the deployment stops. → Mitigation: run the collision query in the target database before merging (see Migration Plan). If collisions exist, stop and decide with the owner which row to keep.
- [Risk] The control panel shows a different set of duplicates than before. → Mitigation: the contract shape and the error code do not change, so the panel needs no code change. Its behaviour changes only for words that are now allowed.
- [Risk] Between V10 running and the new application starting, the old code could insert a word that violates the new key. → Mitigation: the migration and the new code are deployed together, as the app runs its migrations on start.

## Migration Plan

1. Before merging, run in the target database:
   `SELECT normalized, language, count(*) FROM prohibited_word GROUP BY normalized, language HAVING count(*) > 1;`
   The result must be empty.
2. Merge. On start, Flyway applies V10: it drops `uk_prohibited_word_normalized_category` and adds `uk_prohibited_word_normalized_language`.
3. Rollback: a new migration V11 would restore the old constraint. A failed V10 rolls back itself in PostgreSQL, because DDL runs in a transaction.

## Open Questions

None.
