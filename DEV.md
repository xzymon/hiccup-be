# DEV: praca nad kodem i testy od zera, w kontenerach

Aplikacja i baza działają w kontenerach z `compose.dev.yaml` (projekt `hiccup-be-dev`). Potrzebny jest tylko Docker.

Inne warianty: [PROD](PROD.md), [TEST](TEST.md), [LOCAL](LOCAL.md).

> **Zawsze zaczynasz od zera.** Baza jest w pamięci: po starcie ma słownik, ale żadnych postępów,
> a po zatrzymaniu znika.

## Wymagania

- Docker z Docker Compose 2.32 lub nowszym (`docker compose version`).
- Wolne porty 8080 i 5477 (zatrzymaj wariant [LOCAL](LOCAL.md), używa tych samych).

## Raz na komputer: wspólna sieć

```bash
docker network create hiccup-dev
```

Łączy backend, frontend i obrazki. Błąd `already exists` oznacza, że sieć już jest: idź dalej.

## Start

W katalogu `hiccup-be`:

```bash
docker compose -f compose.dev.yaml up --build --watch
```

Zawsze to samo polecenie, za pierwszym i za każdym kolejnym razem. Pierwsze budowanie trwa kilka minut.

Sprawdzenie w drugim terminalu: `curl http://localhost:8080/api/topics`

| Co | Adres |
|----|-------|
| API | http://localhost:8080/api |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| PostgreSQL | `localhost:5477`, baza, użytkownik i hasło: `hiccup` |

## Po zmianie w kodzie

Nic nie rób. Zapis pliku w `src/` lub `api/` przebudowuje obraz i podmienia aplikację (ok. pół minuty).
Baza działa dalej, więc postępy w tym czasie zostają.

## Stop

**1.** `Ctrl+C` zatrzymuje kontenery.

**2.** Usuń je:

```bash
docker compose -f compose.dev.yaml down
```

## Reszta aplikacji

Frontend: `hiccup-fe/DEV.md` albo `hiccup-fe/LOCAL.md`; oba łączą się z tym backendem.
Obrazki (opcjonalne): `hiccup-images/DEV.md`. Kolejność jest dowolna.

## Typowe problemy

- **`network hiccup-dev ... could not be found`:** wykonaj krok „Raz na komputer”.
- **Zajęty port 8080 lub 5477:** działa jeszcze wariant LOCAL; zatrzymaj go przez `Ctrl+C`.
- **Podgląd bazy:** `docker compose -f compose.dev.yaml exec postgres psql -U hiccup hiccup`.
