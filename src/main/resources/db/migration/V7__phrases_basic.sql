-- Pierwsza paczka zwrotów. Osobno stojące は, へ, を to partykuły (wa, e, o);
-- dla を romaji_alt dopuszcza też spotykany w Hepburnie zapis 'wo'.

INSERT INTO topic (name) VALUES ('zwroty');

INSERT INTO word (kana, romaji, romaji_kunrei, romaji_alt, difficulty, is_phrase) VALUES
    ('おはよう ございます', 'ohayou gozaimasu', 'ohayou gozaimasu', '{}', 2, true),
    ('ありがとう ございます', 'arigatou gozaimasu', 'arigatou gozaimasu', '{}', 2, true),
    ('おやすみ なさい', 'oyasumi nasai', 'oyasumi nasai', '{}', 2, true),
    ('ごめん なさい', 'gomen nasai', 'gomen nasai', '{}', 2, true),
    ('おねがい します', 'onegai shimasu', 'onegai simasu', '{}', 2, true),
    ('これ は ねこ です', 'kore wa neko desu', 'kore wa neko desu', '{}', 4, true),
    ('これ は なん です か', 'kore wa nan desu ka', 'kore wa nan desu ka', '{}', 5, true),
    ('それ は わたし の かさ です', 'sore wa watashi no kasa desu', 'sore wa watasi no kasa desu', '{}', 5, true),
    ('わたし は がくせい です', 'watashi wa gakusei desu', 'watasi wa gakusei desu', '{}', 4, true),
    ('みず を ください', 'mizu o kudasai', 'mizu o kudasai', '{mizu wo kudasai}', 3, true),
    ('おちゃ を のみます', 'ocha o nomimasu', 'otya o nomimasu', '{ocha wo nomimasu}', 3, true),
    ('すし を たべます', 'sushi o tabemasu', 'susi o tabemasu', '{sushi wo tabemasu}', 3, true),
    ('ほん を よみます', 'hon o yomimasu', 'hon o yomimasu', '{hon wo yomimasu}', 3, true),
    ('きって を かいます', 'kitte o kaimasu', 'kitte o kaimasu', '{kitte wo kaimasu}', 3, true),
    ('がっこう へ いきます', 'gakkou e ikimasu', 'gakkou e ikimasu', '{}', 3, true),
    ('いえ へ かえります', 'ie e kaerimasu', 'ie e kaerimasu', '{}', 3, true),
    ('でんしゃ で いきます', 'densha de ikimasu', 'densya de ikimasu', '{}', 3, true),
    ('えき は どこ です か', 'eki wa doko desu ka', 'eki wa doko desu ka', '{}', 5, true),
    ('いま なんじ です か', 'ima nanji desu ka', 'ima nanzi desu ka', '{}', 4, true),
    ('ねこ が すき です', 'neko ga suki desu', 'neko ga suki desu', '{}', 4, true),
    ('いぬ と ねこ が います', 'inu to neko ga imasu', 'inu to neko ga imasu', '{}', 5, true),
    ('やま に ゆき が あります', 'yama ni yuki ga arimasu', 'yama ni yuki ga arimasu', '{}', 5, true),
    ('きょう は あつい です', 'kyou wa atsui desu', 'kyou wa atui desu', '{}', 4, true),
    ('あした は あめ です', 'ashita wa ame desu', 'asita wa ame desu', '{}', 4, true),
    ('わたし の ともだち です', 'watashi no tomodachi desu', 'watasi no tomodati desu', '{}', 4, true),
    ('しろい いぬ', 'shiroi inu', 'siroi inu', '{}', 2, true),
    ('おおきい やま', 'ookii yama', 'ookii yama', '{}', 2, true),
    ('ちいさい こども', 'chiisai kodomo', 'tiisai kodomo', '{}', 2, true),
    ('あかい はな', 'akai hana', 'akai hana', '{}', 2, true),
    ('あたらしい くるま', 'atarashii kuruma', 'atarasii kuruma', '{}', 2, true);

INSERT INTO word_topic (word_id, topic_id)
SELECT w.id, t.id
FROM word w
JOIN topic t ON t.name = 'zwroty'
WHERE w.is_phrase;

INSERT INTO word_translation (word_id, text, is_primary)
SELECT w.id, v.text, v.is_primary
FROM (VALUES
    ('おはよう ございます', 'dzień dobry (rano)', true),
    ('ありがとう ございます', 'dziękuję bardzo', true),
    ('おやすみ なさい', 'dobranoc', true),
    ('ごめん なさい', 'przepraszam', true),
    ('おねがい します', 'proszę (o coś)', true),
    ('これ は ねこ です', 'to jest kot', true),
    ('これ は なん です か', 'co to jest?', true),
    ('それ は わたし の かさ です', 'to jest mój parasol', true),
    ('わたし は がくせい です', 'jestem studentem', true),
    ('わたし は がくせい です', 'jestem studentką', false),
    ('みず を ください', 'poproszę wodę', true),
    ('おちゃ を のみます', 'piję herbatę', true),
    ('すし を たべます', 'jem sushi', true),
    ('ほん を よみます', 'czytam książkę', true),
    ('きって を かいます', 'kupuję znaczek', true),
    ('がっこう へ いきます', 'idę do szkoły', true),
    ('いえ へ かえります', 'wracam do domu', true),
    ('でんしゃ で いきます', 'jadę pociągiem', true),
    ('えき は どこ です か', 'gdzie jest stacja?', true),
    ('いま なんじ です か', 'która jest godzina?', true),
    ('ねこ が すき です', 'lubię koty', true),
    ('いぬ と ねこ が います', 'są pies i kot', true),
    ('やま に ゆき が あります', 'na górze jest śnieg', true),
    ('きょう は あつい です', 'dzisiaj jest gorąco', true),
    ('あした は あめ です', 'jutro będzie deszcz', true),
    ('わたし の ともだち です', 'to mój przyjaciel', true),
    ('しろい いぬ', 'biały pies', true),
    ('おおきい やま', 'duża góra', true),
    ('ちいさい こども', 'małe dziecko', true),
    ('あかい はな', 'czerwony kwiat', true),
    ('あたらしい くるま', 'nowy samochód', true)
) AS v (kana, text, is_primary)
JOIN word w ON w.kana = v.kana;

-- To samo rozbicie na znaki co w V4; spacje nie są znakami z tabeli kana, więc wypadają.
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
