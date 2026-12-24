# Wdrażanie nowej wersji na produkcję

Produkcja to dwa kontenery z `compose.prod.yaml`: baza i aplikacja. Przy wdrożeniu **podmieniasz tylko
aplikację**. Kontener bazy zostaje, a zmiany schematu i nowe dane (migracje Flyway) aplikacja wykonuje sama
przy starcie.

Pierwsze uruchomienie, porty i hasło opisuje [RUNNING.md](RUNNING.md).

## Zanim zaczniesz

Wszystkie polecenia wykonuj w katalogu projektu, w jednym terminalu. Najpierw zdefiniuj skrót:

```bash
prod() { docker compose -p hiccup-be -f compose.prod.yaml "$@"; }
prod ps
```

`prod ps` ma pokazać działające `app` i `postgres`. Jeśli lista jest pusta, **przerwij**: nazwa projektu
(`-p`) jest inna niż ta, z którą uruchomiono kontenery, i wdrożenie założyłoby drugą, pustą bazę.
Właściwą nazwę pokaże `docker compose ls`.

## Wdrożenie

**1. Testy**

```bash
./gradlew test
```

**2. Kopia bazy.** Migracji nie da się automatycznie cofnąć, więc to jedyna droga powrotu.

```bash
mkdir -p ~/hiccup-backup
KOPIA=~/hiccup-backup/hiccup-$(date +%Y%m%d-%H%M%S).sql
prod exec -T postgres pg_dump -U hiccup hiccup > "$KOPIA"
tail -5 "$KOPIA"      # musi zawierać "PostgreSQL database dump complete"
echo "$KOPIA"
```

**3. Zachowanie obecnego obrazu**

```bash
docker tag hiccup-backend:latest hiccup-backend:poprzednia
```

Zrób to raz na wdrożenie, przed budowaniem. Powtórzone po kroku 4 nadpisze starą wersję nową.

**4. Zbudowanie nowego obrazu.** Stara wersja cały czas działa.

```bash
docker build -t hiccup-backend .
```

**5. Podmiana aplikacji** (kilkanaście sekund przerwy)

```bash
prod up -d --wait
```

**6. Sprawdzenie**

```bash
prod ps                                        # oba kontenery "healthy"
curl http://localhost:8087/api/progress/summary # dotychczasowe postępy
prod exec -T postgres psql -U hiccup hiccup -c \
  'SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 1'
```

Ostatnia migracja ma mieć numer najnowszego pliku w `src/main/resources/db/migration/` i `success = t`.

Jeśli zmienił się kontrakt `api/hiccup-api.yaml`, zaktualizuj też frontend (`npm run api:sync`).

## Gdy coś pójdzie nie tak

Najpierw logi:

```bash
prod logs --tail 100 app
```

### Powrót do poprzedniej wersji

Przywraca stary obraz i bazę z kopii. **Odpowiedzi udzielone po zrobieniu kopii przepadną.**

```bash
KOPIA=~/hiccup-backup/hiccup-....sql           # plik z kroku 2
ls -l "$KOPIA"                                 # upewnij się, że istnieje i nie jest pusty

prod stop app
docker tag hiccup-backend:poprzednia hiccup-backend:latest
prod exec -T postgres dropdb -U hiccup --force hiccup
prod exec -T postgres createdb -U hiccup hiccup
prod exec -T postgres psql -U hiccup -q -v ON_ERROR_STOP=1 hiccup < "$KOPIA"
prod up -d --wait
```

## Na co uważać

- **`prod down -v` kasuje bazę** razem z postępami. Do wdrożenia `down` w ogóle nie jest potrzebne.
- **Kolizja z bazą deweloperską.** `compose.yaml` domyślnie używa tej samej nazwy projektu (`hiccup-be`)
  i usługi (`postgres`). Gdy produkcja działa pod tą nazwą, `./gradlew bootRun` i `docker compose up`
  mogą zastąpić kontener bazy produkcyjnej deweloperskim. Dane zostają w wolumenie, ale aplikacja
  produkcyjna przestaje je widzieć. Naprawia to `prod up -d --wait`. Testy (`./gradlew test`) są bezpieczne.
- **Hasła w `.env`** nie zmieniaj przy wdrożeniu: istniejąca baza zachowuje stare.
- **Wykonanych migracji nie edytuj**, bo aplikacja nie wystartuje (sumy kontrolne). Poprawka = nowa migracja.
- Stare kopie z `~/hiccup-backup` usuwaj ręcznie, a nieużywane obrazy przez `docker image prune`.
