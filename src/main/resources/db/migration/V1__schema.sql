-- Schemat wg docs/01-baza-danych.md

CREATE TYPE script_t        AS ENUM ('HIRAGANA', 'KATAKANA');
CREATE TYPE kana_category_t AS ENUM ('BASIC', 'DAKUTEN', 'HANDAKUTEN', 'YOON');
CREATE TYPE similarity_t    AS ENUM ('VISUAL', 'PHONETIC');
CREATE TYPE exercise_type   AS ENUM ('ROMAJI_TO_KANA', 'KANA_TO_ROMAJI', 'PL_TO_WORD', 'WORD_TO_ROMAJI');
CREATE TYPE distractor_t    AS ENUM ('RANDOM', 'SIMILAR', 'SAME_ROW', 'GENERATED');

-- ===== dane referencyjne =====
CREATE TABLE kana (
    id            smallserial     PRIMARY KEY,
    script        script_t        NOT NULL DEFAULT 'HIRAGANA',
    glyph         text            NOT NULL,
    romaji        text            NOT NULL, -- Hepburn
    romaji_kunrei text            NOT NULL, -- Kunrei (= romaji, gdy brak różnicy)
    romaji_alt    text[]          NOT NULL DEFAULT '{}',
    category      kana_category_t NOT NULL,
    gojuon_row    text            NOT NULL,
    gojuon_col    text,
    sort_order    smallint        NOT NULL,
    UNIQUE (script, glyph)
);

CREATE TABLE kana_similarity (
    kana_a_id smallint     NOT NULL REFERENCES kana (id),
    kana_b_id smallint     NOT NULL REFERENCES kana (id),
    kind      similarity_t NOT NULL,
    weight    smallint     NOT NULL DEFAULT 3 CHECK (weight BETWEEN 1 AND 5),
    PRIMARY KEY (kana_a_id, kana_b_id, kind),
    CHECK (kana_a_id < kana_b_id)
);

CREATE TABLE word (
    id            serial   PRIMARY KEY,
    kana          text     NOT NULL UNIQUE,
    romaji        text     NOT NULL, -- Hepburn, długie samogłoski jako 'ou'
    romaji_kunrei text     NOT NULL, -- Kunrei, ta sama zasada
    romaji_alt    text[]   NOT NULL DEFAULT '{}',
    difficulty    smallint NOT NULL DEFAULT 1 CHECK (difficulty BETWEEN 1 AND 5),
    notes         text
);

CREATE TABLE word_translation (
    id         serial  PRIMARY KEY,
    word_id    int     NOT NULL REFERENCES word (id) ON DELETE CASCADE,
    lang       char(2) NOT NULL DEFAULT 'pl',
    text       text    NOT NULL,
    is_primary boolean NOT NULL DEFAULT false
);
CREATE INDEX word_translation_word_idx ON word_translation (word_id);
CREATE UNIQUE INDEX word_translation_one_primary ON word_translation (word_id, lang) WHERE is_primary;

CREATE TABLE word_kana (
    word_id  int      NOT NULL REFERENCES word (id) ON DELETE CASCADE,
    position smallint NOT NULL,
    kana_id  smallint NOT NULL REFERENCES kana (id),
    PRIMARY KEY (word_id, position)
);
CREATE INDEX word_kana_kana_idx ON word_kana (kana_id);

CREATE TABLE topic (
    id   serial PRIMARY KEY,
    name text   NOT NULL UNIQUE
);

CREATE TABLE word_topic (
    word_id  int NOT NULL REFERENCES word (id) ON DELETE CASCADE,
    topic_id int NOT NULL REFERENCES topic (id) ON DELETE CASCADE,
    PRIMARY KEY (word_id, topic_id)
);

-- ===== użytkownik i historia =====
CREATE TABLE app_user (
    id         serial      PRIMARY KEY,
    username   text        NOT NULL UNIQUE,
    settings   jsonb       NOT NULL DEFAULT '{}',
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE quiz_session (
    id             bigserial       PRIMARY KEY,
    user_id        int             NOT NULL REFERENCES app_user (id),
    exercise_types exercise_type[] NOT NULL,
    config         jsonb           NOT NULL DEFAULT '{}',
    started_at     timestamptz     NOT NULL DEFAULT now(),
    finished_at    timestamptz
);
CREATE INDEX quiz_session_user_idx ON quiz_session (user_id, started_at);

CREATE TABLE question (
    id               bigserial     PRIMARY KEY,
    session_id       bigint        NOT NULL REFERENCES quiz_session (id) ON DELETE CASCADE,
    ordinal          smallint      NOT NULL,
    user_id          int           NOT NULL REFERENCES app_user (id),
    exercise_type    exercise_type NOT NULL,
    kana_id          smallint      REFERENCES kana (id),
    word_id          int           REFERENCES word (id),
    is_correct       boolean,      -- null = jeszcze bez odpowiedzi
    chosen_option_id bigint,       -- FK dodany niżej (cykl); null = pominięte
    response_ms      int,
    answered_at      timestamptz,
    CHECK (num_nonnulls(kana_id, word_id) = 1),
    CHECK ((exercise_type IN ('ROMAJI_TO_KANA', 'KANA_TO_ROMAJI')) = (kana_id IS NOT NULL)),
    CHECK ((answered_at IS NULL) = (is_correct IS NULL)),
    UNIQUE (session_id, ordinal)
);
CREATE INDEX question_user_answered_idx ON question (user_id, answered_at);
CREATE INDEX question_user_kana_idx ON question (user_id, kana_id) WHERE kana_id IS NOT NULL;
CREATE INDEX question_user_word_idx ON question (user_id, word_id) WHERE word_id IS NOT NULL;

CREATE TABLE question_option (
    id              bigserial PRIMARY KEY,
    question_id     bigint    NOT NULL REFERENCES question (id) ON DELETE CASCADE,
    position        smallint  NOT NULL,
    is_correct      boolean   NOT NULL,
    option_kana_id  smallint  REFERENCES kana (id),
    option_word_id  int       REFERENCES word (id),
    option_text     text,
    distractor_kind distractor_t,
    UNIQUE (question_id, position),
    UNIQUE (id, question_id), -- cel złożonego FK z question
    CHECK (num_nonnulls(option_kana_id, option_word_id, option_text) = 1)
);

ALTER TABLE question
    ADD CONSTRAINT question_chosen_option_fk
    FOREIGN KEY (chosen_option_id, id) REFERENCES question_option (id, question_id);

CREATE TABLE user_progress (
    id              bigserial     PRIMARY KEY,
    user_id         int           NOT NULL REFERENCES app_user (id),
    exercise_type   exercise_type NOT NULL,
    kana_id         smallint      REFERENCES kana (id),
    word_id         int           REFERENCES word (id),
    attempts        int           NOT NULL DEFAULT 0,
    correct         int           NOT NULL DEFAULT 0,
    current_streak  int           NOT NULL DEFAULT 0,
    leitner_box     smallint      NOT NULL DEFAULT 0,
    avg_response_ms int,
    last_seen_at    timestamptz,
    next_due_at     timestamptz   NOT NULL DEFAULT now(),
    CHECK (num_nonnulls(kana_id, word_id) = 1)
);
CREATE UNIQUE INDEX user_progress_kana_uq ON user_progress (user_id, exercise_type, kana_id) WHERE kana_id IS NOT NULL;
CREATE UNIQUE INDEX user_progress_word_uq ON user_progress (user_id, exercise_type, word_id) WHERE word_id IS NOT NULL;
CREATE INDEX user_progress_due_idx ON user_progress (user_id, next_due_at);
