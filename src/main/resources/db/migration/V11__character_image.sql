-- Ścieżka obrazka postaci na serwerze obrazków (hiccup-images), np. 'bleach/kurosaki-ichigo.png'.
-- null = postać bez przypisanego obrazka. Plik może jeszcze nie istnieć.

ALTER TABLE anime_character ADD COLUMN image_path text UNIQUE;

-- <seria>/<nazwisko>-<imię>.png: małe litery, bez apostrofów. Zapisana na stałe, więc późniejsza poprawka
-- romaji nie zmienia nazwy pliku. Kolejne postacie dostają ścieżkę w swojej migracji.
UPDATE anime_character c
SET image_path = regexp_replace(lower(s.name), '[^a-z0-9]+', '-', 'g') || '/'
    || regexp_replace(replace(lower(c.romaji), '''', ''), '[^a-z0-9]+', '-', 'g') || '.png'
FROM anime_series s
WHERE s.id = c.series_id;
