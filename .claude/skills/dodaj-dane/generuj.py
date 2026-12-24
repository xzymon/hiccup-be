#!/usr/bin/env python3
"""Generuje migrację Flyway ze słówkami i postaciami.

  generuj.py --stan           wypisuje to, co już jest w słowniku
  generuj.py paczka.json      sprawdza dane i zapisuje kolejną migrację V<n>__<nazwa>.sql
  generuj.py paczka.json --na-sucho   to samo, ale SQL tylko wypisuje

Stan słownika pochodzi z wykonania wszystkich migracji w tymczasowym kontenerze PostgreSQL. Nowa migracja
jest tam próbnie wykonywana, zanim trafi do repozytorium. Bazy deweloperskiej i produkcyjnej skrypt nie rusza.
"""
import argparse
import json
import re
import subprocess
import sys
import time
import uuid
from pathlib import Path

MIGRATIONS = Path(__file__).resolve().parents[3] / "src/main/resources/db/migration"
IMAGE = "postgres:18-alpine"
PARTICLES = {"は": ("wa", "wa"), "へ": ("e", "e"), "を": ("o", "o")}
WORD_KEYS = {"kana", "romaji", "pl", "topics", "difficulty", "notes"}
CHARACTER_KEYS = {"series", "family", "given", "romaji"}


class Database:
    """Tymczasowy PostgreSQL z wykonanymi migracjami."""

    def __enter__(self):
        self.name = f"hiccup-seed-{uuid.uuid4().hex[:8]}"
        subprocess.run(["docker", "run", "-d", "--rm", "--name", self.name, "--network", "none",
                        "--tmpfs", "/var/lib/postgresql", "-e", "POSTGRES_HOST_AUTH_METHOD=trust", IMAGE],
                       check=True, stdout=subprocess.DEVNULL)
        try:
            for _ in range(120):
                # po TCP, bo serwer używany przy inicjalizacji słucha tylko na gnieździe
                if subprocess.run(["docker", "exec", self.name, "pg_isready", "-q", "-h", "127.0.0.1"]).returncode == 0:
                    break
                time.sleep(0.5)
            else:
                sys.exit("Tymczasowa baza nie wystartowała.")
            for _, path in migrations():
                self.run(path.read_text(encoding="utf-8"), path.name)
        except BaseException:
            self.__exit__()
            raise
        return self

    def __exit__(self, *_):
        subprocess.run(["docker", "rm", "-f", self.name], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)

    def run(self, sql, label):
        done = subprocess.run(["docker", "exec", "-i", self.name, "psql", "-U", "postgres", "-qAtX", "-1",
                               "-v", "ON_ERROR_STOP=1"], input=sql, text=True, encoding="utf-8", capture_output=True)
        if done.returncode != 0:
            sys.exit(f"Błąd SQL w {label}:\n{done.stderr}")
        return done.stdout

    def rows(self, query):
        return json.loads(self.run(f"SELECT coalesce(json_agg(q), '[]') FROM ({query}) q;", "zapytaniu"))


def migrations():
    found = [(int(m[1]), p) for p in MIGRATIONS.glob("V*.sql") if (m := re.match(r"V(\d+)__", p.name))]
    return sorted(found)


class State:
    def __init__(self, db):
        self.kana = {k["glyph"]: (k["romaji"], k["romaji_kunrei"])
                     for k in db.rows("SELECT glyph, romaji, romaji_kunrei FROM kana WHERE script = 'HIRAGANA'")}
        self.topics = [t["name"] for t in db.rows("SELECT name FROM topic ORDER BY id")]
        self.series = [s["name"] for s in db.rows("SELECT name FROM anime_series ORDER BY id")]
        self.words = {w["kana"]: w for w in db.rows("""
            SELECT w.kana, w.romaji, w.difficulty,
                   ARRAY(SELECT text FROM word_translation t WHERE t.word_id = w.id ORDER BY is_primary DESC, id) AS pl,
                   ARRAY(SELECT t.name FROM word_topic wt JOIN topic t ON t.id = wt.topic_id
                         WHERE wt.word_id = w.id ORDER BY t.id) AS topics
            FROM word w ORDER BY w.id""")}
        self.characters = db.rows("""
            SELECT s.name AS series, c.family_kana AS family, c.given_kana AS given, c.romaji, c.image_path
            FROM anime_character c JOIN anime_series s ON s.id = c.series_id ORDER BY c.id""")

    def show(self):
        print("KATEGORIE:", ", ".join(self.topics))
        print("SERIE:", ", ".join(self.series))
        print("\nSŁOWA I ZWROTY (kana | romaji | tłumaczenia | kategorie):")
        for w in self.words.values():
            print(f"{w['kana']} | {w['romaji']} | {'; '.join(w['pl'])} | {', '.join(w['topics'])}")
        print("\nPOSTACIE (seria | kana | romaji):")
        for c in self.characters:
            print(f"{c['series']} | {' '.join(filter(None, (c['family'], c['given'])))} | {c['romaji']}")


# ───────────── romaji: te same zasady co RomajiConverter.java ─────────────

def split(kana, glyphs):
    tokens, i = [], 0
    while i < len(kana):
        size = 2 if kana[i:i + 2] in glyphs and len(kana[i:i + 2]) == 2 else 1
        token = kana[i:i + size]
        if token != "っ" and token not in glyphs:
            raise ValueError(f"nieobsługiwany znak '{token}' w '{kana}' (tylko hiragana, bez katakany, kanji i 'ー')")
        tokens.append(token)
        i += size
    return tokens


def word_romaji(kana, glyphs, kind):
    out, previous = "", ""
    for token in split(kana, glyphs):
        if token == "っ":
            if previous == "っ":
                raise ValueError(f"podwójne っ w '{kana}'")
        else:
            romaji = glyphs[token][kind]
            if previous == "っ":
                if romaji[0] in "aiueo":
                    raise ValueError(f"っ przed samogłoską w '{kana}'")
                out += "t" if romaji.startswith("ch") else romaji[0]
            elif previous == "ん" and romaji[0] in "aiueoy":
                out += "'"
            out += romaji
        previous = token
    if previous == "っ":
        raise ValueError(f"っ na końcu '{kana}'")
    return out


def to_romaji(text, glyphs, kind):
    if " " not in text:
        return word_romaji(text, glyphs, kind)
    return " ".join(PARTICLES[w][kind] if w in PARTICLES else word_romaji(w, glyphs, kind) for w in text.split(" "))


def difficulty(kana, glyphs):
    """1-5; ta sama skala co w pierwszych paczkach (V4, V7)."""
    if " " in kana:
        return min(5, len(kana.split(" ")))
    tokens = split(kana, glyphs)
    base = 1 if len(tokens) <= 2 else 2 if len(tokens) == 3 else 3
    return min(4, base + 2 * any(len(t) == 2 for t in tokens) + ("っ" in tokens))


# ───────────── sprawdzanie paczki ─────────────

class Batch:
    def __init__(self, spec, state):
        self.state, self.errors, self.notes = state, [], []
        self.new_topics, self.new_series = [], []
        self.words, self.links, self.translations, self.characters = [], [], [], []
        self.name = spec.get("migration", "")
        if not re.fullmatch(r"[a-z0-9]+(_[a-z0-9]+)*", self.name):
            self.errors.append("'migration': potrzebna nazwa z małych liter, cyfr i '_', np. words_clothes")
        if unknown := set(spec) - {"migration", "words", "characters"}:
            self.errors.append(f"nieznane pola: {', '.join(sorted(unknown))}")
        self.meanings = {}
        for word in state.words.values():
            for text in word["pl"]:
                self.meanings.setdefault(text.lower(), []).append(word["kana"])
        self.seen, self.images = set(), {c["image_path"] for c in state.characters}
        for item in spec.get("words", []):
            self.attempt(item, self.add_word, WORD_KEYS)
        for item in spec.get("characters", []):
            self.attempt(item, self.add_character, CHARACTER_KEYS)

    def attempt(self, item, add, allowed):
        label = item.get("romaji") or item.get("kana") or item
        try:
            if unknown := set(item) - allowed:
                raise ValueError(f"nieznane pola {sorted(unknown)}")
            for key, value in item.items():
                for text in value if isinstance(value, list) else [value]:
                    if isinstance(text, str) and (not text or text != " ".join(text.split())):
                        raise ValueError(f"puste pole albo zbędne spacje w '{key}'")
            add(item)
        except KeyError as e:
            self.errors.append(f"{label}: brak pola {e}")
        except ValueError as e:
            self.errors.append(f"{label}: {e}")

    def romaji(self, kana, expected):
        """Hepburn i Kunrei ze znaków; podane romaji to kontrola, czy kana jest tym, o co chodziło."""
        glyphs = self.state.kana
        hepburn, kunrei = to_romaji(kana, glyphs, 0), to_romaji(kana, glyphs, 1)
        if re.sub(r"\s", "", expected.lower()) != hepburn.replace(" ", ""):
            raise ValueError(f"'{kana}' czyta się '{hepburn}', a podano '{expected}'")
        return hepburn, kunrei

    @staticmethod
    def canonical(name, existing, new):
        """Istniejąca nazwa bez względu na wielkość liter albo nowa."""
        for known in existing + new:
            if known.lower() == name.lower():
                return known
        new.append(name)
        return name

    def add_word(self, item):
        kana, texts = item["kana"], item["pl"]
        if kana in self.seen:
            raise ValueError(f"'{kana}' powtarza się w paczce: połącz tłumaczenia i kategorie w jeden wpis")
        self.seen.add(kana)
        if not texts or not item["topics"]:
            raise ValueError("potrzebne co najmniej jedno tłumaczenie i jedna kategoria")
        if len({t.lower() for t in texts}) != len(texts):
            raise ValueError("powtórzone tłumaczenie")
        hepburn, kunrei = self.romaji(kana, item["romaji"])
        level = item.get("difficulty", difficulty(kana, self.state.kana))
        if level not in range(1, 6):
            raise ValueError("difficulty musi być od 1 do 5")
        topics = list(dict.fromkeys(self.canonical(t, self.state.topics, self.new_topics) for t in item["topics"]))
        old = self.state.words.get(kana)
        if old:
            texts = [t for t in texts if t.lower() not in {o.lower() for o in old["pl"]}]
            topics = [t for t in topics if t not in old["topics"]]
            added = [f"tłumaczenie '{t}'" for t in texts] + [f"kategoria '{t}'" for t in topics]
            self.notes.append(f"{kana} ({hepburn}, {old['pl'][0]}) już jest: "
                              + ("dochodzi " + ", ".join(added) if added else "pominięte"))
        else:
            alt = [" ".join("wo" if k == "を" else r for k, r in zip(kana.split(" "), hepburn.split(" ")))] \
                if "を" in kana.split(" ") and " " in kana else []
            self.words.append((kana, hepburn, kunrei, alt, level, " " in kana, item.get("notes")))
        for text in texts:
            if same := self.meanings.get(text.lower()):
                self.notes.append(f"{kana}: tłumaczenie '{text}' ma też {', '.join(same)}")
            self.meanings.setdefault(text.lower(), []).append(kana)
        self.links += [(kana, t) for t in topics]
        self.translations += [(kana, t, not old and i == 0) for i, t in enumerate(texts)]

    def add_character(self, item):
        family, given = item.get("family"), item["given"]
        if " " in (family or "") + given:
            raise ValueError("nazwisko i imię bez spacji w środku")
        hepburn, kunrei = self.romaji(" ".join(filter(None, (family, given))), item["romaji"])
        hepburn, kunrei = (" ".join(w.capitalize() for w in r.split(" ")) for r in (hepburn, kunrei))
        series = self.canonical(item["series"], self.state.series, self.new_series)
        key = (series, family, given)
        if key in self.seen:
            raise ValueError("postać powtarza się w paczce")
        self.seen.add(key)
        if any((c["series"], c["family"], c["given"]) == key for c in self.state.characters):
            self.notes.append(f"{hepburn} ({series}) już jest: pominięte")
            return
        # ta sama zasada co w V11
        slug = lambda text: re.sub(r"[^a-z0-9]+", "-", text.lower().replace("'", "")).strip("-")
        image = f"{slug(series)}/{slug(hepburn)}.png"
        if not slug(series):
            raise ValueError(f"nazwa serii '{series}' musi być zapisana literami łacińskimi")
        if image in self.images:
            raise ValueError(f"obrazek {image} należy już do innej postaci")
        self.images.add(image)
        self.characters.append((series, family, given, hepburn, kunrei, image))

    # ───────────── SQL ─────────────

    def sql(self):
        parts = ["-- Wygenerowane przez .claude/skills/dodaj-dane/generuj.py. Po wykonaniu nie edytować:"
                 " poprawka = nowa migracja."]
        if self.new_topics:
            parts.append(f"INSERT INTO topic (name) VALUES\n{rows((t,) for t in self.new_topics)};")
        if self.words:
            parts.append("INSERT INTO word (kana, romaji, romaji_kunrei, romaji_alt, difficulty, is_phrase, notes) VALUES\n"
                         f"{rows(self.words)};")
        if self.links:
            parts.append(f"""INSERT INTO word_topic (word_id, topic_id)
SELECT w.id, t.id
FROM (VALUES
{rows(self.links)}
) AS v (kana, topic)
JOIN word w ON w.kana = v.kana
JOIN topic t ON t.name = v.topic;""")
        if self.translations:
            parts.append(f"""INSERT INTO word_translation (word_id, text, is_primary)
SELECT w.id, v.text, v.is_primary
FROM (VALUES
{rows((i, *t) for i, t in enumerate(self.translations, 1))}
) AS v (ordinal, kana, text, is_primary)
JOIN word w ON w.kana = v.kana
ORDER BY v.ordinal;""")
        if self.words:
            parts.append(WORD_KANA)
        if self.new_series:
            parts.append(f"INSERT INTO anime_series (name) VALUES\n{rows((s,) for s in self.new_series)};")
        if self.characters:
            parts.append(f"""INSERT INTO anime_character (series_id, family_kana, given_kana, romaji, romaji_kunrei, image_path)
SELECT s.id, v.family_kana, v.given_kana, v.romaji, v.romaji_kunrei, v.image_path
FROM (VALUES
{rows((i, *c) for i, c in enumerate(self.characters, 1))}
) AS v (ordinal, series, family_kana, given_kana, romaji, romaji_kunrei, image_path)
JOIN anime_series s ON s.name = v.series
ORDER BY v.ordinal;""")
        return "\n\n".join(parts) + "\n"

    def is_empty(self):
        return not (self.words or self.links or self.translations or self.characters)

    def verify(self, db):
        """Stan bazy po próbnym wykonaniu migracji."""
        after, before = State(db), self.state
        checks = {
            "liczba słów": len(after.words) == len(before.words) + len(self.words),
            "liczba postaci": len(after.characters) == len(before.characters) + len(self.characters),
            "kategorie słów": all(t in after.words[k]["topics"] for k, t in self.links),
            "tłumaczenia": all(t in after.words[k]["pl"] for k, t, _ in self.translations),
            "jedno główne tłumaczenie": not db.rows("""SELECT w.kana FROM word w LEFT JOIN word_translation t
                ON t.word_id = w.id AND t.is_primary GROUP BY w.id HAVING count(t.id) <> 1"""),
        }
        stored = {r["kana"]: r["n"] for r in db.rows(
            "SELECT w.kana, count(*) AS n FROM word w JOIN word_kana k ON k.word_id = w.id GROUP BY w.id")}
        checks["rozbicie na znaki"] = all(
            stored.get(w[0]) == sum(t != "っ" for t in split(w[0].replace(" ", ""), before.kana)) for w in self.words)
        if failed := [name for name, ok in checks.items() if not ok]:
            sys.exit(f"Migracja wykonała się, ale wynik jest zły: {', '.join(failed)}. Nic nie zapisano.")

    def report(self):
        if self.new_topics:
            print("NOWE KATEGORIE:", ", ".join(self.new_topics))
        if self.new_series:
            print("NOWE SERIE:", ", ".join(self.new_series))
        if self.words:
            print(f"\nNOWE SŁOWA I ZWROTY: {len(self.words)}")
            for w in self.words:
                texts = [t for k, t, _ in self.translations if k == w[0]]
                print(f"  {w[0]} | {w[1]} | {'; '.join(texts)} | {', '.join(t for k, t in self.links if k == w[0])}")
        if self.characters:
            print(f"\nNOWE POSTACIE: {len(self.characters)}\n| Postać | Plik |\n|--------|------|")
            for c in self.characters:
                print(f"| {c[3]} | `{c[5]}` |")
        if self.notes:
            print("\nUWAGI:\n  " + "\n  ".join(self.notes))


WORD_KANA = """-- To samo rozbicie na znaki co w V4.
INSERT INTO word_kana (word_id, position, kana_id)
SELECT w.id, row_number() OVER (PARTITION BY w.id ORDER BY p.i), k.id
FROM word w
CROSS JOIN LATERAL generate_series(1, char_length(w.kana)) AS p (i)
JOIN kana k ON k.script = 'HIRAGANA'
    AND k.glyph = CASE
        WHEN substr(w.kana, p.i + 1, 1) IN ('ゃ', 'ゅ', 'ょ') THEN substr(w.kana, p.i, 2)
        ELSE substr(w.kana, p.i, 1)
    END
WHERE NOT EXISTS (SELECT 1 FROM word_kana wk WHERE wk.word_id = w.id);"""


def literal(value):
    if value is None:
        return "NULL"
    if isinstance(value, bool):
        return str(value).lower()
    if isinstance(value, int):
        return str(value)
    if isinstance(value, list):
        return literal("{" + ",".join(f'"{v}"' for v in value) + "}")
    return "'" + value.replace("'", "''") + "'"


def rows(items):
    return ",\n".join("    (" + ", ".join(map(literal, item)) + ")" for item in items)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("paczka", nargs="?", type=Path)
    parser.add_argument("--stan", action="store_true")
    parser.add_argument("--na-sucho", action="store_true")
    args = parser.parse_args()
    if args.stan == bool(args.paczka):
        parser.error("podaj plik paczki albo --stan")
    spec = json.loads(args.paczka.read_text(encoding="utf-8")) if args.paczka else None

    with Database() as db:
        state = State(db)
        if args.stan:
            return state.show()
        batch = Batch(spec, state)
        if batch.errors:
            sys.exit("Nic nie zapisano. Do poprawy:\n  " + "\n  ".join(batch.errors))
        batch.report()
        if batch.is_empty():
            return print("\nWszystko już jest w słowniku, migracja niepotrzebna.")
        sql = batch.sql()
        db.run(sql, "nowej migracji")
        batch.verify(db)

    path = MIGRATIONS / f"V{migrations()[-1][0] + 1}__{batch.name}.sql"
    if args.na_sucho:
        print(f"\n--- {path.name} (nie zapisano)\n{sql}")
    else:
        with path.open("x", encoding="utf-8") as file:
            file.write(sql)
        print(f"\nZapisano {path.relative_to(MIGRATIONS.parents[4])} (próbnie wykonana, dane sprawdzone).")


if __name__ == "__main__":
    main()
