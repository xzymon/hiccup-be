-- Wygenerowane przez .claude/skills/dodaj-dane/generuj.py. Po wykonaniu nie edytować: poprawka = nowa migracja.

INSERT INTO anime_series (name) VALUES
    ('Saiki');

INSERT INTO anime_character (series_id, family_kana, given_kana, romaji, romaji_kunrei, image_path)
SELECT s.id, v.family_kana, v.given_kana, v.romaji, v.romaji_kunrei, v.image_path
FROM (VALUES
    (1, 'Saiki', 'さいき', 'くすお', 'Saiki Kusuo', 'Saiki Kusuo', 'saiki/saiki-kusuo.png'),
    (2, 'Saiki', 'ねんどう', 'りき', 'Nendou Riki', 'Nendou Riki', 'saiki/nendou-riki.png'),
    (3, 'Saiki', 'かいどう', 'しゅん', 'Kaidou Shun', 'Kaidou Syun', 'saiki/kaidou-shun.png'),
    (4, 'Saiki', 'てるはし', 'ここみ', 'Teruhashi Kokomi', 'Teruhasi Kokomi', 'saiki/teruhashi-kokomi.png'),
    (5, 'Saiki', 'はいろ', 'きねし', 'Hairo Kineshi', 'Hairo Kinesi', 'saiki/hairo-kineshi.png'),
    (6, 'Saiki', 'くぼやす', 'あれん', 'Kuboyasu Aren', 'Kuboyasu Aren', 'saiki/kuboyasu-aren.png'),
    (7, 'Saiki', 'ゆめはら', 'ちよ', 'Yumehara Chiyo', 'Yumehara Tiyo', 'saiki/yumehara-chiyo.png'),
    (8, 'Saiki', 'とりつか', 'れいた', 'Toritsuka Reita', 'Torituka Reita', 'saiki/toritsuka-reita.png'),
    (9, 'Saiki', 'あいうら', 'みこと', 'Aiura Mikoto', 'Aiura Mikoto', 'saiki/aiura-mikoto.png'),
    (10, 'Saiki', 'さいき', 'くうすけ', 'Saiki Kuusuke', 'Saiki Kuusuke', 'saiki/saiki-kuusuke.png')
) AS v (ordinal, series, family_kana, given_kana, romaji, romaji_kunrei, image_path)
JOIN anime_series s ON s.name = v.series
ORDER BY v.ordinal;
