# Hiccup: analiza struktury bazy danych

Opis projektu i wymagań: [00-przeglad.md](00-przeglad.md). Architektura backendu, w tym migracje
Flyway, które realizują ten schemat: [02-architektura-backend.md](02-architektura-backend.md).

## 1. Funkcjonalności, które baza musi obsłużyć

| Kod ćwiczenia      | Pytanie                  | Odpowiedzi (do wyboru)          | Element nauki |
|--------------------|--------------------------|---------------------------------|---------------|
| `ROMAJI_TO_KANA`   | sylaba w romaji (`ka`)   | 3–4 znaki hiragany (`か`, `が`, `ち`, …) | znak    |
| `KANA_TO_ROMAJI`   | znak hiragany (`か`)     | 3–4 sylaby w romaji             | znak          |
| `PL_TO_WORD`       | słowo po polsku (`kot`)  | 2–3 słowa w hiraganie (`ねこ`, `いぬ`, …) | słowo |
| `WORD_TO_ROMAJI`   | słowo w hiraganie (`ねこ`) | 2–3 zapisy w romaji (`neko`, `neto`, …) | słowo |
| `WORD_TO_ROMAJI_TYPED` | słowo lub zwrot (`これ は ねこ です`) | wpisywana (`kore wa neko desu`) | słowo |
| `NAME_TO_ROMAJI_TYPED` | nazwisko i imię postaci (`くろさき いちご`) | wpisywana (`Kurosaki Ichigo`) | postać |

Do tego dochodzi **śledzenie postępów**: co umiem, co mi sprawia problem i **z czym konkretnie mi się myli**
(np. `ぬ` ↔ `め`, `さ` ↔ `ち`, `shi` ↔ `chi`).

## 2. Najważniejsze decyzje projektowe

1. **Słowniki oddzielnie od historii.** Tabele `kana` i `word` to dane referencyjne (seed). Wszystko,
   co dotyczy użytkownika (odpowiedzi, postęp), trzymamy w osobnych tabelach.
2. **Zapisujemy każdą odpowiedź łącznie z pokazanymi opcjami.** Same "dobrze/źle" nie wystarczy, żeby
   wykryć pomyłki: trzeba wiedzieć, *co* wybrałem i *spośród czego*. Na tym opiera się analiza problemów.
3. **Element nauki to znak albo słowo.** Odpowiedź i postęp wskazują na `kana_id` **albo** `word_id`
   (dwie kolumny FK z `CHECK`, że ustawiona jest dokładnie jedna). Dzięki temu FK działają naprawdę,
   bez polimorficznych "item_type + item_id".
4. **Postęp liczymy per (użytkownik, element, typ ćwiczenia).** Rozpoznanie `か` → `ka` i wskazanie `か`
   dla `ka` to dwie różne umiejętności, często o różnej trudności.
5. **Tabela `user_progress` to agregat (cache).** Da się ją w całości odtworzyć z `question`, ale jest
   potrzebna do szybkiego wyboru "co ćwiczyć teraz" (powtórki w odstępach / system Leitnera).
6. **Użytkownik od początku.** Nawet jeśli na razie korzystam tylko ja, tabela `app_user` niewiele kosztuje,
   a oszczędza późniejszej migracji.
7. **Gotowość na katakanę.** Kolumna `script` w `kana` (na razie tylko `HIRAGANA`).
8. **Romaji: Hepburn jako zapis główny, Kunrei jako informacja.** Pytania i opcje pokazują zawsze
   zapis Hepburna. Po udzieleniu odpowiedzi ekran informacji zwrotnej pokazuje też zapis Kunrei,
   jeśli się różni (np. `し`: **shi**, Kunrei: *si*). Dlatego Kunrei ma własną kolumnę
   (`romaji_kunrei`), a nie siedzi w liście wariantów.
9. **Długie samogłoski zapisujemy jako `ou`, `aa`, `uu` itd.** (bez makronów `ō`), czyli znak po znaku,
   tak jak da się to wpisać z klawiatury. Ta sama zasada obowiązuje w zapisie Kunrei
   (oficjalny Kunrei używa daszka: `ô`, ale go nie stosujemy).

## 3. Diagram ER

```mermaid
erDiagram
    kana ||--o{ kana_similarity : "a / b"
    kana ||--o{ word_kana : "występuje w"
    word ||--o{ word_kana : "składa się z"
    word ||--o{ word_translation : "tłumaczenia"
    word }o--o{ topic : "word_topic"
    app_user ||--o{ quiz_session : ""
    quiz_session ||--o{ question : ""
    question ||--o{ question_option : "pokazane opcje"
    kana ||--o{ question : "pytanie o znak"
    word ||--o{ question : "pytanie o słowo"
    app_user ||--o{ user_progress : ""
    kana ||--o{ user_progress : ""
    word ||--o{ user_progress : ""
```

## 4. Tabele

### 4.1 Dane referencyjne

**`kana`**: pojedynczy znak lub kombinacja (yōon, np. `きゃ`).

| kolumna        | typ           | opis |
|----------------|---------------|------|
| id             | smallserial PK | |
| script         | enum `HIRAGANA` / `KATAKANA` | na przyszłość |
| glyph          | text, unique w ramach script | `か`, `きゃ` |
| romaji         | text          | zapis główny (Hepburn): `shi`, `tsu`, `fu` |
| romaji_kunrei  | text          | zapis Kunrei: `si`, `tu`, `hu` (tam, gdzie się nie różni, to samo co `romaji`) |
| romaji_alt     | text[]        | inne akceptowane warianty, tylko na potrzeby przyszłego wpisywania z klawiatury (np. Nihon-shiki `di` dla `ぢ`) |
| category       | enum `BASIC` / `DAKUTEN` / `HANDAKUTEN` / `YOON` | grupy do odblokowywania |
| gojuon_row     | text          | rząd tabeli: `a`, `ka`, `sa`, … (do generowania dystraktorów i lekcji) |
| gojuon_col     | text          | samogłoska: `a`, `i`, `u`, `e`, `o` |
| sort_order     | smallint      | kolejność nauki |

**`kana_similarity`**: pary łatwe do pomylenia, wpisane ręcznie (`ぬ/め`, `わ/ね/れ`, `る/ろ`, `さ/ち`,
`は/ほ`, `い/り`, `シ/ツ` w przyszłości). Służy do dobierania **trudnych dystraktorów**.

| kolumna   | typ | opis |
|-----------|-----|------|
| kana_a_id | FK kana | `kana_a_id < kana_b_id` (jedna para = jeden wiersz) |
| kana_b_id | FK kana | |
| kind      | enum `VISUAL` / `PHONETIC` | podobny kształt albo podobne brzmienie (`ji`: じ/ぢ) |
| weight    | smallint 1–5 | jak bardzo podobne |

**`word`**: słowo zapisane hiraganą.

| kolumna    | typ  | opis |
|------------|------|------|
| id         | serial PK | |
| kana       | text unique | `ねこ` |
| romaji        | text | Hepburn, długie samogłoski jako `ou`: `neko`, `ojiisan`, `chikatetsu` |
| romaji_kunrei | text | Kunrei, ta sama zasada dla długich samogłosek: `neko`, `oziisan`, `tikatetu` |
| romaji_alt    | text[] | inne warianty akceptowane przy wpisywaniu (np. `mizu wo kudasai`) |
| is_phrase  | bool | zwrot z kilku słów rozdzielonych spacją; tylko w `WORD_TO_ROMAJI_TYPED` |
| difficulty | smallint 1–5 | |
| notes      | text | np. "は jako partykuła czyta się *wa*" |

**`word_translation`**: tłumaczenia na polski (jedno słowo może mieć kilka znaczeń).

| kolumna    | typ | opis |
|------------|-----|------|
| id         | serial PK | |
| word_id    | FK word | |
| lang       | char(2), domyślnie `pl` | |
| text       | text | `kot` |
| is_primary | bool | to tłumaczenie pokazujemy w ćwiczeniu `PL_TO_WORD` |

**`word_kana`**: z jakich znaków składa się słowo (generowane automatycznie przy seedzie).
Pozwala **odblokowywać tylko te słowa, których wszystkie znaki już znam**, oraz pokazać
"słowa z tym znakiem".

| kolumna  | typ | opis |
|----------|-----|------|
| word_id  | FK word | PK (word_id, position) |
| position | smallint | |
| kana_id  | FK kana | |

**`topic`** + **`word_topic`**: kategorie słówek (zwierzęta, jedzenie, liczby, …), relacja wiele-do-wielu.

**`anime_series`** (`id`, `name`) i **`anime_character`**: postacie z anime, osobny rodzaj elementu nauki.

| kolumna       | typ | opis |
|---------------|-----|------|
| id            | serial PK | |
| series_id     | FK anime_series | |
| family_kana   | text null | nazwisko (null = postać ma tylko imię) |
| given_kana    | text | imię |
| romaji        | text | Hepburn, kolejność japońska: `Kurosaki Ichigo` |
| romaji_kunrei | text | `Kurosaki Itigo` |
| image_path    | text null | obrazek na serwerze `hiccup-images`: `bleach/kurosaki-ichigo.png` (null = brak) |

`question` i `user_progress` wskazują na postać kolumną `character_id`; `CHECK` pilnuje, że ustawiony jest
dokładnie jeden z `kana_id`, `word_id`, `character_id`.

### 4.2 Użytkownik i historia

**`app_user`**: `id`, `username` (unique), `created_at`, `settings jsonb` (np. liczba opcji 3 czy 4,
romaji z makronami czy bez).

**`quiz_session`**: jedna seria pytań.

| kolumna        | typ | opis |
|----------------|-----|------|
| id             | bigserial PK | |
| user_id        | FK app_user | |
| exercise_types | exercise_type[] | jakie typy ćwiczeń były w sesji (mogą być mieszane) |
| config         | jsonb | zakres znaków/tematów, liczba opcji, liczba pytań |
| started_at     | timestamptz | |
| finished_at    | timestamptz null | null = sesja przerwana |

**`question`**: jedno pytanie w sesji i odpowiedź na nie. **Najważniejsza tabela do analizy.**
Pytania (z opcjami) powstają przy starcie sesji; kolumny odpowiedzi (`is_correct`, `chosen_option_id`,
`response_ms`, `answered_at`) są wypełniane, gdy odpowiem. Pytanie bez odpowiedzi = sesja przerwana.

| kolumna          | typ | opis |
|------------------|-----|------|
| id               | bigserial PK | |
| session_id       | FK quiz_session | |
| ordinal          | smallint | numer pytania w sesji |
| user_id          | FK app_user | zdenormalizowane dla wygody zapytań |
| exercise_type    | enum | jeden z 4 typów |
| kana_id          | FK kana null | element, o który pytano… |
| word_id          | FK word null | …albo słowo (CHECK: dokładnie jedno) |
| is_correct       | bool null | null = jeszcze bez odpowiedzi |
| chosen_option_id | FK question_option null | null = pominięte / timeout |
| answer_text      | text null | wpisana odpowiedź (tylko `WORD_TO_ROMAJI_TYPED`); null = pominięte |
| response_ms      | int | czas odpowiedzi: wolna poprawna odpowiedź też świadczy o słabym opanowaniu |
| answered_at      | timestamptz null | |

**`question_option`**: opcje pokazane w danym pytaniu.

| kolumna         | typ | opis |
|-----------------|-----|------|
| id              | bigserial PK | |
| question_id       | FK question | |
| position        | smallint | kolejność na ekranie |
| is_correct      | bool | |
| option_kana_id  | FK kana null | dla `ROMAJI_TO_KANA` / `KANA_TO_ROMAJI` |
| option_word_id  | FK word null | dla `PL_TO_WORD` |
| option_text     | text null | dla `WORD_TO_ROMAJI`: dystraktory to często **wygenerowane** błędne zapisy (`neko` → `nego`, `shi` → `chi`), których nie ma w słowniku |
| distractor_kind | enum null | `RANDOM` / `SIMILAR` / `SAME_ROW` / `GENERATED`: jak powstał dystraktor; pozwala sprawdzić, który rodzaj najczęściej mnie łapie |

> `question.chosen_option_id` → `question_option` i `question_option.question_id` → `question` tworzą cykl,
> ale nie przeszkadza on we wstawianiu: przy starcie sesji wstawiamy `question` (z `chosen_option_id = null`),
> potem jego opcje, a `chosen_option_id` ustawiamy dopiero przy odpowiedzi. Dodatkowo FK sprawdza,
> czy wybrana opcja należy do tego pytania (złożony klucz `(id, question_id)`).

**`user_progress`**: aktualny stan opanowania (agregat).

| kolumna         | typ | opis |
|-----------------|-----|------|
| user_id         | FK app_user | |
| exercise_type   | enum | |
| kana_id / word_id | FK null | CHECK: dokładnie jedno; unikalność przez dwa indeksy częściowe |
| attempts        | int | |
| correct         | int | |
| current_streak  | int | poprawne z rzędu |
| leitner_box     | smallint 0–5 | pudełko w systemie Leitnera |
| avg_response_ms | int | |
| last_seen_at    | timestamptz | |
| next_due_at     | timestamptz | kiedy element ma wrócić do powtórki |

## 5. DDL (PostgreSQL), szkic

Obowiązujący schemat to migracje w `src/main/resources/db/migration/` (np. postacie z anime: `V9`).

```sql
CREATE TYPE script_t        AS ENUM ('HIRAGANA', 'KATAKANA');
CREATE TYPE kana_category_t AS ENUM ('BASIC', 'DAKUTEN', 'HANDAKUTEN', 'YOON');
CREATE TYPE similarity_t    AS ENUM ('VISUAL', 'PHONETIC');
CREATE TYPE exercise_type   AS ENUM ('ROMAJI_TO_KANA', 'KANA_TO_ROMAJI', 'PL_TO_WORD', 'WORD_TO_ROMAJI', 'WORD_TO_ROMAJI_TYPED',
                                     'NAME_TO_ROMAJI_TYPED');
CREATE TYPE distractor_t    AS ENUM ('RANDOM', 'SIMILAR', 'SAME_ROW', 'GENERATED');

-- ===== dane referencyjne =====
CREATE TABLE kana (
    id          smallserial PRIMARY KEY,
    script      script_t        NOT NULL DEFAULT 'HIRAGANA',
    glyph       text            NOT NULL,
    romaji        text            NOT NULL,  -- Hepburn
    romaji_kunrei text            NOT NULL,  -- Kunrei (= romaji, gdy brak różnicy)
    romaji_alt    text[]          NOT NULL DEFAULT '{}',
    category    kana_category_t NOT NULL,
    gojuon_row  text            NOT NULL,
    gojuon_col  text,
    sort_order  smallint        NOT NULL,
    UNIQUE (script, glyph)
);

CREATE TABLE kana_similarity (
    kana_a_id smallint     NOT NULL REFERENCES kana(id),
    kana_b_id smallint     NOT NULL REFERENCES kana(id),
    kind      similarity_t NOT NULL,
    weight    smallint     NOT NULL DEFAULT 3 CHECK (weight BETWEEN 1 AND 5),
    PRIMARY KEY (kana_a_id, kana_b_id, kind),
    CHECK (kana_a_id < kana_b_id)
);

CREATE TABLE word (
    id          serial PRIMARY KEY,
    kana        text     NOT NULL UNIQUE,
    romaji        text     NOT NULL,  -- Hepburn, długie samogłoski jako 'ou'
    romaji_kunrei text     NOT NULL,  -- Kunrei, ta sama zasada
    romaji_alt    text[]   NOT NULL DEFAULT '{}',
    difficulty  smallint NOT NULL DEFAULT 1 CHECK (difficulty BETWEEN 1 AND 5),
    notes       text,
    is_phrase   boolean  NOT NULL DEFAULT false,
    CHECK (is_phrase = (kana LIKE '% %'))
);

CREATE TABLE word_translation (
    id         serial  PRIMARY KEY,
    word_id    int     NOT NULL REFERENCES word(id) ON DELETE CASCADE,
    lang       char(2) NOT NULL DEFAULT 'pl',
    text       text    NOT NULL,
    is_primary boolean NOT NULL DEFAULT false
);
CREATE UNIQUE INDEX word_translation_one_primary
    ON word_translation (word_id, lang) WHERE is_primary;

CREATE TABLE word_kana (
    word_id  int      NOT NULL REFERENCES word(id) ON DELETE CASCADE,
    position smallint NOT NULL,
    kana_id  smallint NOT NULL REFERENCES kana(id),
    PRIMARY KEY (word_id, position)
);
CREATE INDEX ON word_kana (kana_id);

CREATE TABLE topic (
    id   serial PRIMARY KEY,
    name text NOT NULL UNIQUE          -- 'zwierzęta', 'jedzenie', ...
);
CREATE TABLE word_topic (
    word_id  int NOT NULL REFERENCES word(id)  ON DELETE CASCADE,
    topic_id int NOT NULL REFERENCES topic(id) ON DELETE CASCADE,
    PRIMARY KEY (word_id, topic_id)
);

-- ===== użytkownik i historia =====
CREATE TABLE app_user (
    id         serial PRIMARY KEY,
    username   text        NOT NULL UNIQUE,
    settings   jsonb       NOT NULL DEFAULT '{}',
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE quiz_session (
    id             bigserial PRIMARY KEY,
    user_id        int             NOT NULL REFERENCES app_user(id),
    exercise_types exercise_type[] NOT NULL,
    config         jsonb           NOT NULL DEFAULT '{}',
    started_at     timestamptz     NOT NULL DEFAULT now(),
    finished_at    timestamptz
);

CREATE TABLE question (
    id               bigserial PRIMARY KEY,
    session_id       bigint        NOT NULL REFERENCES quiz_session(id) ON DELETE CASCADE,
    ordinal          smallint      NOT NULL,
    user_id          int           NOT NULL REFERENCES app_user(id),
    exercise_type    exercise_type NOT NULL,
    kana_id          smallint      REFERENCES kana(id),
    word_id          int           REFERENCES word(id),
    is_correct       boolean,      -- null = jeszcze bez odpowiedzi
    chosen_option_id bigint,       -- FK dodany niżej (cykl)
    response_ms      int,
    answered_at      timestamptz,
    answer_text      text,         -- wpisana odpowiedź
    CHECK (answer_text IS NULL OR (exercise_type = 'WORD_TO_ROMAJI_TYPED' AND chosen_option_id IS NULL)),
    CHECK (num_nonnulls(kana_id, word_id) = 1),
    CHECK ((exercise_type IN ('ROMAJI_TO_KANA','KANA_TO_ROMAJI')) = (kana_id IS NOT NULL)),
    CHECK ((answered_at IS NULL) = (is_correct IS NULL)),
    UNIQUE (session_id, ordinal)
);
CREATE INDEX ON question (user_id, answered_at);
CREATE INDEX ON question (user_id, kana_id) WHERE kana_id IS NOT NULL;
CREATE INDEX ON question (user_id, word_id) WHERE word_id IS NOT NULL;

CREATE TABLE question_option (
    id              bigserial PRIMARY KEY,
    question_id       bigint   NOT NULL REFERENCES question(id) ON DELETE CASCADE,
    position        smallint NOT NULL,
    is_correct      boolean  NOT NULL,
    option_kana_id  smallint REFERENCES kana(id),
    option_word_id  int      REFERENCES word(id),
    option_text     text,
    distractor_kind distractor_t,
    UNIQUE (question_id, position),
    UNIQUE (id, question_id),          -- cel złożonego FK z question
    CHECK (num_nonnulls(option_kana_id, option_word_id, option_text) = 1)
);

ALTER TABLE question
    ADD CONSTRAINT question_chosen_option_fk
    FOREIGN KEY (chosen_option_id, id) REFERENCES question_option(id, question_id);

CREATE TABLE user_progress (
    id              bigserial PRIMARY KEY,
    user_id         int           NOT NULL REFERENCES app_user(id),
    exercise_type   exercise_type NOT NULL,
    kana_id         smallint      REFERENCES kana(id),
    word_id         int           REFERENCES word(id),
    attempts        int           NOT NULL DEFAULT 0,
    correct         int           NOT NULL DEFAULT 0,
    current_streak  int           NOT NULL DEFAULT 0,
    leitner_box     smallint      NOT NULL DEFAULT 0,
    avg_response_ms int,
    last_seen_at    timestamptz,
    next_due_at     timestamptz   NOT NULL DEFAULT now(),
    CHECK (num_nonnulls(kana_id, word_id) = 1)
);
CREATE UNIQUE INDEX ON user_progress (user_id, exercise_type, kana_id) WHERE kana_id IS NOT NULL;
CREATE UNIQUE INDEX ON user_progress (user_id, exercise_type, word_id) WHERE word_id IS NOT NULL;
CREATE INDEX ON user_progress (user_id, next_due_at);
```

## 6. Przykładowe zapytania analityczne

**Z czym mylę znaki** (znak, o który pytano, i to, co wybrałem):

```sql
SELECT k.glyph AS pytanie, k.romaji,
       COALESCE(ck.glyph, o.option_text) AS wybrane,
       count(*) AS ile_razy
FROM question a
JOIN kana k           ON k.id = a.kana_id
JOIN question_option o  ON o.id = a.chosen_option_id
LEFT JOIN kana ck     ON ck.id = o.option_kana_id
WHERE a.user_id = $1 AND a.is_correct = false
GROUP BY 1, 2, 3
ORDER BY ile_razy DESC
LIMIT 20;
```

**Najsłabsze znaki** (skuteczność i czas, z minimalną liczbą prób):

```sql
SELECT k.glyph, p.exercise_type,
       round(100.0 * p.correct / p.attempts) AS skutecznosc_proc,
       p.avg_response_ms
FROM user_progress p
JOIN kana k ON k.id = p.kana_id
WHERE p.user_id = $1 AND p.attempts >= 5
ORDER BY p.correct::numeric / p.attempts, p.avg_response_ms DESC;
```

**Słowa, które mogę już ćwiczyć** (wszystkie ich znaki są opanowane, np. `leitner_box >= 2`):

```sql
SELECT w.*
FROM word w
WHERE NOT EXISTS (
    SELECT 1 FROM word_kana wk
    WHERE wk.word_id = w.id
      AND NOT EXISTS (
          SELECT 1 FROM user_progress p
          WHERE p.user_id = $1 AND p.kana_id = wk.kana_id
            AND p.exercise_type = 'KANA_TO_ROMAJI' AND p.leitner_box >= 2));
```

## 7. Dobór dystraktorów (logika backendu, nie bazy)

- **Znaki:** mieszanka 1× `SIMILAR` (z `kana_similarity` lub z historii moich pomyłek),
  1× `SAME_ROW`/ta sama samogłoska (`ka` → `ki`, `ku`) i reszta `RANDOM` spośród znaków, które już znam.
- **`PL_TO_WORD`:** słowa z tego samego tematu albo o podobnej długości / wspólnych znakach.
- **`WORD_TO_ROMAJI`:** wygenerowane błędne zapisy: zamiana jednego znaku na podobny
  (`ね` → `れ` daje `reko`), dakuten (`ko` → `go`), długość samogłoski (`ou` ↔ `o`), pominięte `っ`.

## 8. Zasady zapisu romaji (ustalone)

- **Hepburn** jest zapisem głównym: tylko on pojawia się w pytaniach i opcjach do wyboru.
- **Kunrei** jest pokazywany po odpowiedzi, na ekranie informacji zwrotnej, gdy różni się od Hepburna:

  | kana | Hepburn | Kunrei |
  |------|---------|--------|
  | し / ち / つ / ふ | shi / chi / tsu / fu | si / ti / tu / hu |
  | じ / ぢ / づ | ji / ji / zu | zi / zi / zu |
  | しゃ / ちゃ / じゃ | sha / cha / ja | sya / tya / zya |
  | ちかてつ | chikatetsu | tikatetu |

  Romaji Kunrei słowa da się wygenerować automatycznie z `word_kana` + `kana.romaji_kunrei`
  (z uwzględnieniem `っ` i `ん`), więc przy seedzie wystarczy podać hiraganę i Hepburna, a skrypt
  wypełni resztę i sprawdzi zgodność.
- **Długie samogłoski** zapisujemy znak po znaku, bez makronów: `おとうさん` → `otousan`,
  `おかあさん` → `okaasan`, `くうき` → `kuuki`. Tak samo w Kunrei.
- **Małe `っ`** podwaja następną spółgłoskę: `きって` → `kitte`; przed `ち` w Hepburnie `tch`
  (`まっちゃ` → `matcha`, Kunrei `mattya`).
- **`ん` przed samogłoską lub `y`** zapisujemy z apostrofem: `きんえん` → `kin'en`.
- **Zwroty:** słowa rozdziela spacja, a partykuły `は`/`へ`/`を` stoją osobno i czyta się je `wa`/`e`/`o`.
  Wariant `wo` jest w `romaji_alt`.

## 9. Na później (poza zakresem MVP)

- Katakana (już przewidziana w `script`).
- Audio (kolumna `audio_url` w `kana` / `word`).
- Algorytm SM-2 zamiast Leitnera (dodatkowa kolumna `ease_factor` w `user_progress`).
