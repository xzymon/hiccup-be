-- Wygenerowane przez .claude/skills/dodaj-dane/generuj.py. Po wykonaniu nie edytować: poprawka = nowa migracja.

INSERT INTO topic (name) VALUES
    ('kolory');

INSERT INTO word (kana, romaji, romaji_kunrei, romaji_alt, difficulty, is_phrase, notes) VALUES
    ('しろい', 'shiroi', 'siroi', '{}', 2, false, NULL),
    ('くろい', 'kuroi', 'kuroi', '{}', 2, false, NULL),
    ('あおい', 'aoi', 'aoi', '{}', 2, false, NULL),
    ('みどり', 'midori', 'midori', '{}', 2, false, NULL),
    ('あかい', 'akai', 'akai', '{}', 2, false, NULL),
    ('きいろい', 'kiiroi', 'kiiroi', '{}', 3, false, NULL),
    ('だいだいいろ', 'daidaiiro', 'daidaiiro', '{}', 3, false, NULL),
    ('むらさき', 'murasaki', 'murasaki', '{}', 3, false, NULL),
    ('ももいろ', 'momoiro', 'momoiro', '{}', 3, false, NULL),
    ('ちゃいろい', 'chairoi', 'tyairoi', '{}', 4, false, NULL),
    ('こんいろ', 'kon''iro', 'kon''iro', '{}', 3, false, NULL),
    ('はいいろ', 'haiiro', 'haiiro', '{}', 3, false, NULL),
    ('あかるい', 'akarui', 'akarui', '{}', 3, false, NULL),
    ('くらい', 'kurai', 'kurai', '{}', 2, false, NULL),
    ('とうめい', 'toumei', 'toumei', '{}', 3, false, NULL),
    ('うすい', 'usui', 'usui', '{}', 2, false, NULL),
    ('こい', 'koi', 'koi', '{}', 1, false, NULL);

INSERT INTO word_topic (word_id, topic_id)
SELECT w.id, t.id
FROM (VALUES
    ('しろい', 'kolory'),
    ('くろい', 'kolory'),
    ('あおい', 'kolory'),
    ('みどり', 'kolory'),
    ('あかい', 'kolory'),
    ('きいろい', 'kolory'),
    ('だいだいいろ', 'kolory'),
    ('むらさき', 'kolory'),
    ('ももいろ', 'kolory'),
    ('ちゃいろい', 'kolory'),
    ('こんいろ', 'kolory'),
    ('はいいろ', 'kolory'),
    ('あかるい', 'kolory'),
    ('くらい', 'kolory'),
    ('とうめい', 'kolory'),
    ('うすい', 'kolory'),
    ('こい', 'kolory')
) AS v (kana, topic)
JOIN word w ON w.kana = v.kana
JOIN topic t ON t.name = v.topic;

INSERT INTO word_translation (word_id, text, is_primary)
SELECT w.id, v.text, v.is_primary
FROM (VALUES
    (1, 'しろい', 'biały', true),
    (2, 'くろい', 'czarny', true),
    (3, 'あおい', 'niebieski', true),
    (4, 'みどり', 'zielony', true),
    (5, 'あかい', 'czerwony', true),
    (6, 'きいろい', 'żółty', true),
    (7, 'だいだいいろ', 'pomarańczowy', true),
    (8, 'むらさき', 'fioletowy', true),
    (9, 'ももいろ', 'różowy', true),
    (10, 'ちゃいろい', 'brązowy', true),
    (11, 'こんいろ', 'granatowy', true),
    (12, 'はいいろ', 'szary', true),
    (13, 'あかるい', 'jasny', true),
    (14, 'くらい', 'ciemny', true),
    (15, 'とうめい', 'przezroczysty', true),
    (16, 'うすい', 'blady', true),
    (17, 'こい', 'intensywny', true)
) AS v (ordinal, kana, text, is_primary)
JOIN word w ON w.kana = v.kana
ORDER BY v.ordinal;

-- To samo rozbicie na znaki co w V4.
INSERT INTO word_kana (word_id, position, kana_id)
SELECT w.id, row_number() OVER (PARTITION BY w.id ORDER BY p.i), k.id
FROM word w
CROSS JOIN LATERAL generate_series(1, char_length(w.kana)) AS p (i)
JOIN kana k ON k.script = 'HIRAGANA'
    AND k.glyph = CASE
        WHEN substr(w.kana, p.i + 1, 1) IN ('ゃ', 'ゅ', 'ょ') THEN substr(w.kana, p.i, 2)
        ELSE substr(w.kana, p.i, 1)
    END
WHERE NOT EXISTS (SELECT 1 FROM word_kana wk WHERE wk.word_id = w.id);
