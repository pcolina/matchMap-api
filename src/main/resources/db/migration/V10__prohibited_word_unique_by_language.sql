ALTER TABLE prohibited_word DROP CONSTRAINT uk_prohibited_word_normalized_category;

ALTER TABLE prohibited_word ADD CONSTRAINT uk_prohibited_word_normalized_language UNIQUE (normalized, language);
