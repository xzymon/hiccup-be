-- Postacie z anime: osobny rodzaj elementu nauki, obok znaków i słów.

CREATE TABLE anime_series (
    id   serial PRIMARY KEY,
    name text   NOT NULL UNIQUE
);

CREATE TABLE anime_character (
    id            serial PRIMARY KEY,
    series_id     int    NOT NULL REFERENCES anime_series (id),
    family_kana   text,           -- nazwisko; null = postać ma tylko imię
    given_kana    text   NOT NULL,
    romaji        text   NOT NULL, -- Hepburn, kolejność japońska: nazwisko imię
    romaji_kunrei text   NOT NULL,
    UNIQUE NULLS NOT DISTINCT (series_id, family_kana, given_kana)
);

ALTER TABLE question ADD COLUMN character_id int REFERENCES anime_character (id);
ALTER TABLE question DROP CONSTRAINT question_check;  -- dokładnie jeden element
ALTER TABLE question DROP CONSTRAINT question_answer_text_only_typed;
ALTER TABLE question
    ADD CONSTRAINT question_one_item CHECK (num_nonnulls(kana_id, word_id, character_id) = 1),
    ADD CONSTRAINT question_character_type
        CHECK ((exercise_type = 'NAME_TO_ROMAJI_TYPED') = (character_id IS NOT NULL)),
    ADD CONSTRAINT question_answer_text_only_typed
        CHECK (answer_text IS NULL OR (exercise_type IN ('WORD_TO_ROMAJI_TYPED', 'NAME_TO_ROMAJI_TYPED')
            AND chosen_option_id IS NULL));
CREATE INDEX question_user_character_idx ON question (user_id, character_id) WHERE character_id IS NOT NULL;

ALTER TABLE user_progress ADD COLUMN character_id int REFERENCES anime_character (id);
ALTER TABLE user_progress DROP CONSTRAINT user_progress_check;  -- dokładnie jeden element
ALTER TABLE user_progress
    ADD CONSTRAINT user_progress_one_item CHECK (num_nonnulls(kana_id, word_id, character_id) = 1);
CREATE UNIQUE INDEX user_progress_character_uq
    ON user_progress (user_id, exercise_type, character_id) WHERE character_id IS NOT NULL;
