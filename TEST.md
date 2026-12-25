# TEST: próba „jak na produkcji”

Dwa kontenery z `compose.test.yaml` (projekt `hiccup-test`), http://localhost:8097/api. Konfiguracja pochodzi
z `compose.prod.yaml`, ale obraz (`hiccup-backend:test`), baza (`hiccup-test_db`), port i sieć są osobne.
**Nic, co zrobisz w TEST, nie zmienia PROD.** Dane przeżywają zatrzymanie.

Inne warianty: [PROD](PROD.md), [DEV](DEV.md), [LOCAL](LOCAL.md).

## Co chcę zrobić?

| Sytuacja | Rozdział |
|----------|----------|
| TEST nie istnieje albo chcę świeżą kopię PROD | [A. Utworzenie z PROD](#a-utworzenie-lub-odświeżenie-z-prod) |
| TEST istnieje, ale jest zatrzymany | [B. Uruchomienie](#b-uruchomienie-zatrzymanego-test) |
| TEST działa, wgrywam nową wersję | [C. Dokrętka](#c-dokrętka-nowa-wersja) |

Typowa próba przed zmianą PROD: **A**, potem **C**.

Polecenia wykonuj w katalogu `hiccup-be`, w jednym terminalu. Zacznij od skrótu:

```bash
tst() { docker compose -f compose.test.yaml "$@"; }
```

## A. Utworzenie lub odświeżenie z PROD

**1. Wspólna sieć** backendu, frontendu i obrazków. Błąd `already exists` oznacza, że sieć już jest: idź dalej.

```bash
docker network create hiccup-test
```

**2. Kopia wersji i bazy z PROD.** PROD musi działać; skrypt tylko z niego czyta.

```bash
scripts/test-from-prod.sh
```

Skrypt bierze obraz, na którym działa PROD, i **zastępuje całą bazę TEST** kopią bazy PROD. Możesz go powtarzać:
każde wykonanie przywraca TEST do obecnego stanu PROD.

**3. Sprawdzenie:** oba adresy mają zwrócić te same postępy.

```bash
curl http://localhost:8087/api/progress/summary   # PROD
curl http://localhost:8097/api/progress/summary   # TEST
```

**4. Reszta aplikacji:** `hiccup-images/TEST.md` i `hiccup-fe/TEST.md`, w obu rozdział A.
Aplikacja będzie pod http://localhost:8096.

## B. Uruchomienie zatrzymanego TEST

```bash
tst up -d --wait
tst ps               # "healthy"
```

Dane są takie jak przed zatrzymaniem.

Zatrzymanie: `tst stop`. Logi: `tst logs -f`. Po restarcie komputera TEST sam nie wstaje.

## C. Dokrętka (nowa wersja)

**1. Testy automatyczne:** `./gradlew test`

**2. Nowy obraz i podmiana.** Migracje wykonają się na kopii danych z PROD.

```bash
docker build -t hiccup-backend:test .
tst up -d --wait
```

**3. Sprawdzenie**

```bash
tst ps                                            # oba kontenery "healthy"
curl http://localhost:8097/api/progress/summary   # postępy nadal są
tst exec -T postgres psql -U hiccup hiccup -c \
  'SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 1'
```

Gdy coś nie działa: `tst logs --tail 100 app`, popraw kod i powtórz krok 2. Jeśli zmieniasz migrację, która już się
tu wykonała, najpierw odśwież bazę (rozdział A).

**4. Wgranie na PROD:** [PROD.md, rozdział C](PROD.md#c-dokrętka-nowa-wersja). Nie wykonuj wcześniej rozdziału A,
bo zastąpi sprawdzony obraz wersją z PROD.

## Usunięcie TEST

```bash
tst down -v
```

Nie dotyka PROD. Ponowne utworzenie: rozdział A.

## Na co uważać

- **Hasło do bazy** jest wspólne z PROD (`HICCUP_DB_PASSWORD` w `.env`).
- **Nie myl skrótów:** `down -v` wykonane przez `prod` skasowałoby prawdziwe dane.
- **`network hiccup-test ... could not be found`:** `docker network create hiccup-test`.
