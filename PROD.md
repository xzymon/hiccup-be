# PROD: używanie aplikacji

Dwa kontenery z `compose.prod.yaml` (projekt `hiccup-prod`): baza i aplikacja, http://localhost:8087/api.
Dane są w wolumenie `hiccup-prod_db`: przeżywają zatrzymanie, dokrętkę i restart komputera.

Inne warianty: [TEST](TEST.md), [DEV](DEV.md), [LOCAL](LOCAL.md).

## Co chcę zrobić?

| Sytuacja | Rozdział |
|----------|----------|
| `docker volume ls -q --filter name=hiccup-prod_db` nic nie wypisuje | [A. Od zera](#a-od-zera-tylko-raz) |
| PROD istnieje, ale jest zatrzymany | [B. Uruchomienie](#b-uruchomienie-zatrzymanego-prod) |
| PROD istnieje, wgrywam nową wersję | [C. Dokrętka](#c-dokrętka-nowa-wersja) |

Polecenia wykonuj w katalogu `hiccup-be`, w jednym terminalu. Zacznij od skrótu:

```bash
prod() { docker compose -f compose.prod.yaml "$@"; }
```

## A. Od zera (tylko raz)

**1. Wspólna sieć** backendu, frontendu i obrazków. Błąd `already exists` oznacza, że sieć już jest: idź dalej.

```bash
docker network create hiccup-prod
```

**2. Hasło do bazy.** Skopiuj plik i wpisz własne `HICCUP_DB_PASSWORD`. Ustaw je **teraz**: działa tylko przy
tworzeniu bazy.

```bash
cp -n .env.example .env
```

**3. Obraz i start**

```bash
docker build -t hiccup-backend .
prod up -d --wait
```

**4. Sprawdzenie**

```bash
prod ps                                 # oba kontenery "healthy"
curl http://localhost:8087/api/topics   # lista tematów
```

**5. Reszta aplikacji:** `hiccup-images/PROD.md`, potem `hiccup-fe/PROD.md`, w obu rozdział A.
Aplikacja będzie pod http://localhost:8086.

## B. Uruchomienie zatrzymanego PROD

```bash
prod up -d --wait
prod ps              # "healthy"
```

Dane są takie jak przed zatrzymaniem. Kolejność uruchamiania backendu, frontendu i obrazków jest dowolna.
Podgląd bazy: `prod exec postgres psql -U hiccup hiccup`.

Zatrzymanie: `prod stop`. Logi: `prod logs -f`.
Kontenery wstają same po restarcie komputera, dopóki nie zatrzymasz ich przez `prod stop`.

## C. Dokrętka (nowa wersja)

Podmieniasz tylko aplikację. Kontener bazy zostaje, a migracje Flyway aplikacja wykonuje sama przy starcie.
Najpierw sprawdź nową wersję w [TEST](TEST.md#c-dokrętka-nowa-wersja), na kopii danych z PROD.

**1. Kopia bazy.** Migracji nie da się automatycznie cofnąć, więc to jedyna droga powrotu.

```bash
mkdir -p ~/hiccup-backup
KOPIA=~/hiccup-backup/hiccup-$(date +%Y%m%d-%H%M%S).sql
prod exec -T postgres pg_dump -U hiccup hiccup > "$KOPIA"
tail -5 "$KOPIA"      # musi zawierać "PostgreSQL database dump complete"
echo "$KOPIA"
```

**2. Zachowanie obecnego obrazu.** Raz na dokrętkę, przed następnym krokiem; powtórzone później nadpisze starą
wersję nową.

```bash
docker tag hiccup-backend:latest hiccup-backend:poprzednia
```

**3. Nowy obraz.** Wykonaj **jedno** z dwóch poleceń. Działająca wersja jeszcze się nie zmienia.

```bash
docker tag hiccup-backend:test hiccup-backend:latest   # zalecane: dokładnie ten obraz, który sprawdziłeś w TEST
docker build -t hiccup-backend .              # bez TEST: obraz z obecnych plików projektu
```

**4. Podmiana** (kilkanaście sekund przerwy)

```bash
prod up -d --wait
```

**5. Sprawdzenie**

```bash
prod ps                                         # oba kontenery "healthy"
curl http://localhost:8087/api/progress/summary # dotychczasowe postępy
prod exec -T postgres psql -U hiccup hiccup -c \
  'SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 1'
```

Ostatnia migracja ma mieć numer najnowszego pliku w `src/main/resources/db/migration/` i `success = t`.
Gdy coś nie działa: `prod logs --tail 100 app`.

**6. Frontend.** Jeśli zmienił się `api/hiccup-api.yaml`, dokręć też frontend: `hiccup-fe/PROD.md`.

### Powrót do poprzedniej wersji

Przywraca stary obraz i bazę z kopii. **Odpowiedzi udzielone po zrobieniu kopii przepadną.**

```bash
KOPIA=~/hiccup-backup/hiccup-....sql           # plik z kroku 1
tail -5 "$KOPIA"                               # upewnij się, że istnieje i jest kompletny

prod stop app
docker tag hiccup-backend:poprzednia hiccup-backend:latest
prod exec -T postgres dropdb -U hiccup --force hiccup
prod exec -T postgres createdb -U hiccup hiccup
prod exec -T postgres psql -U hiccup -q -v ON_ERROR_STOP=1 hiccup < "$KOPIA"
prod up -d --wait
```

## Na co uważać

- **`prod down -v` kasuje bazę** razem z postępami. Żaden scenariusz go nie wymaga.
- **Hasła w `.env`** nie zmieniaj po utworzeniu PROD: baza zachowuje stare i aplikacja się nie połączy.
- **Wykonanych migracji nie edytuj**, bo aplikacja nie wystartuje (sumy kontrolne). Poprawka = nowa migracja.
- **Port 8087** jest dostępny tylko z tego komputera, bo aplikacja nie ma jeszcze logowania.
  Inny port: `HICCUP_PORT` w `.env`.
- Stare kopie z `~/hiccup-backup` usuwaj ręcznie.
- **`network hiccup-prod ... could not be found`:** `docker network create hiccup-prod`.
