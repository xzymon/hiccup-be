-- Wygenerowane przez .claude/skills/dodaj-dane/generuj.py. Po wykonaniu nie edytować: poprawka = nowa migracja.

INSERT INTO topic (name) VALUES
    ('emocje');

INSERT INTO word (kana, romaji, romaji_kunrei, romaji_alt, difficulty, is_phrase, notes) VALUES
    ('あい', 'ai', 'ai', '{}', 1, false, NULL),
    ('はらだち', 'haradachi', 'haradati', '{}', 3, false, NULL),
    ('にくしみ', 'nikushimi', 'nikusimi', '{}', 3, false, NULL),
    ('へんけん', 'henken', 'henken', '{}', 3, false, NULL),
    ('ゆうじょう', 'yuujou', 'yuuzyou', '{}', 4, false, NULL),
    ('しっと', 'shitto', 'sitto', '{}', 3, false, NULL),
    ('ほこり', 'hokori', 'hokori', '{}', 2, false, NULL),
    ('ようじん', 'youjin', 'youzin', '{}', 3, false, NULL),
    ('はんかん', 'hankan', 'hankan', '{}', 3, false, NULL),
    ('そっちょくさ', 'sotchokusa', 'sottyokusa', '{}', 4, false, NULL),
    ('いかり', 'ikari', 'ikari', '{}', 2, false, NULL),
    ('けんきょさ', 'kenkyosa', 'kenkyosa', '{}', 4, false, NULL),
    ('かんしゃ', 'kansha', 'kansya', '{}', 4, false, NULL);

INSERT INTO word_topic (word_id, topic_id)
SELECT w.id, t.id
FROM (VALUES
    ('あい', 'emocje'),
    ('はらだち', 'emocje'),
    ('にくしみ', 'emocje'),
    ('へんけん', 'emocje'),
    ('ゆうじょう', 'emocje'),
    ('しっと', 'emocje'),
    ('ほこり', 'emocje'),
    ('ようじん', 'emocje'),
    ('はんかん', 'emocje'),
    ('そっちょくさ', 'emocje'),
    ('いかり', 'emocje'),
    ('けんきょさ', 'emocje'),
    ('かんしゃ', 'emocje')
) AS v (kana, topic)
JOIN word w ON w.kana = v.kana
JOIN topic t ON t.name = v.topic;

INSERT INTO word_translation (word_id, text, is_primary)
SELECT w.id, v.text, v.is_primary
FROM (VALUES
    (1, 'あい', 'miłość', true),
    (2, 'はらだち', 'rozdrażnienie', true),
    (3, 'にくしみ', 'nienawiść', true),
    (4, 'へんけん', 'uprzedzenie', true),
    (5, 'ゆうじょう', 'przyjaźń', true),
    (6, 'しっと', 'zawiść', true),
    (7, 'ほこり', 'duma', true),
    (8, 'ようじん', 'ostrożność', true),
    (9, 'はんかん', 'antypatia', true),
    (10, 'そっちょくさ', 'szczerość', true),
    (11, 'いかり', 'gniew', true),
    (12, 'けんきょさ', 'pokora', true),
    (13, 'かんしゃ', 'wdzięczność', true)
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
