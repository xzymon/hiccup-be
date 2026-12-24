-- Wpisywanie odpowiedzi i zwroty z kilku słów.

ALTER TABLE word ADD COLUMN is_phrase boolean NOT NULL DEFAULT false;
-- słowa zwrotu rozdziela pojedyncza spacja
ALTER TABLE word ADD CONSTRAINT word_phrase_has_spaces CHECK (is_phrase = (kana LIKE '% %'));

ALTER TABLE question ADD COLUMN answer_text text; -- wpisana odpowiedź; null = pominięte albo ćwiczenie z wyborem
ALTER TABLE question ADD CONSTRAINT question_answer_text_only_typed
    CHECK (answer_text IS NULL OR (exercise_type = 'WORD_TO_ROMAJI_TYPED' AND chosen_option_id IS NULL));
