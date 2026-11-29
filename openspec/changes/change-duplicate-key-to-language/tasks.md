# Tasks

## 1. Duplicate rule on create

- [x] 1.1 Test first: creating `Ejemplo` in `es` with category `SEXUAL` when `Ejemplo` already exists in `es` with category `HATE` is rejected with `DUPLICATE_WORD`. Covers "Same word in another category of the same language is rejected". Then change `exists` in the repository and the create check to the normalized form and language.
- [x] 1.2 Test first: creating `Ejemplo` in `es` with category `HATE` when `Ejemplo` already exists in `en` with category `HATE` succeeds, and both words are listed. Covers "Same word in another language is accepted". Then the change from 1.1 must make this pass without further production code.
- [x] 1.3 Test first: creating a duplicate keeps the existing rejection and the message without the word. Covers "Duplicate word is rejected" (its scenario now uses language). Then no further production code is expected; this task confirms the rule is unchanged for the same language and category.

## 2. Database key

- [x] 2.1 Test first: after migration V10, inserting a second row with the same normalized form and language but a different category fails with a unique violation, and inserting the same word in another language succeeds. Covers "Same word in another category of the same language is rejected" at database level. Then add `V10__prohibited_word_unique_by_language.sql`: drop `uk_prohibited_word_normalized_category`, add `uk_prohibited_word_normalized_language` unique on `(normalized, language)`.
- [x] 2.2 Check the existing data before the migration: run the collision query from design.md (Migration Plan, step 1) on the local development database and confirm it returns no rows. No automated test: this is a data check, not a behaviour, and the production database must run the same query before deployment.

## 3. Duplicate rule on update

- [x] 3.1 Test first: editing a word so that its normalized form and language equal another word with a different category is rejected with `DUPLICATE_WORD`, and the stored word is unchanged. Covers "Edit that duplicates another word is rejected". Then change `existsOther` to the normalized form, language and the excluded id.
- [x] 3.2 Test first: the concurrent edit scenario still maps the database violation to `DUPLICATE_WORD` with the key on language. Covers "Concurrent edit that duplicates another word is rejected". Then the service mapping needs no further change; the test must be updated to use the language key.

## 4. Spec and coverage

- [ ] 4.1 Update `ProhibitedWordScenarioCoverageIT` to expect 19 scenarios, and name each new scenario in a test: "Same word in another category of the same language is rejected" and "Same word in another language is accepted". Covers the scenario coverage rule.
