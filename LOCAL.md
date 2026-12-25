# LOCAL: praca nad kodem bez kontenerów

Aplikacja i baza działają bezpośrednio na Twoim komputerze. Docker nie jest potrzebny.

Inne warianty: [PROD](PROD.md), [TEST](TEST.md), [DEV](DEV.md).

> **Zawsze zaczynasz od zera.** Baza jest tymczasowa: po starcie ma słownik, ale żadnych postępów,
> a po zatrzymaniu znika.

## Wymagania

- Serwer PostgreSQL, najlepiej 18 jak na PROD (`postgres --version`). Musi być zainstalowany, ale usługa systemowa
  nie musi działać: skrypt uruchamia własną, osobną bazę.
- Dowolne JDK 17+ do uruchomienia Gradle. JDK 25, na którym działa aplikacja, Gradle pobierze sam.
- Wolne porty 8080 i 5477 (zatrzymaj wariant [DEV](DEV.md), używa tych samych).

## Start

W katalogu `hiccup-be`, w dwóch terminalach:

```bash
scripts/local-db.sh      # terminal 1: baza; zostaw otwarty
```

```bash
./gradlew bootRun        # terminal 2: aplikacja, gdy terminal 1 pokaże „ready to accept connections”
```

Sprawdzenie: `curl http://localhost:8080/api/topics`

| Co | Adres |
|----|-------|
| API | http://localhost:8080/api |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Kontrakt OpenAPI | http://localhost:8080/hiccup-api.yaml |
| PostgreSQL | `psql -h localhost -p 5477 -U hiccup hiccup` |

## Po zmianie w kodzie

`Ctrl+C` w terminalu 2 i ponownie `./gradlew bootRun`. Baza działa dalej, więc postępy w tym czasie zostają.

## Stop

`Ctrl+C` w terminalu 2, potem w terminalu 1. To drugie usuwa bazę.

## Reszta aplikacji

Frontend: `hiccup-fe/LOCAL.md` (kod z dysku, Node z kontenera). Obrazki (opcjonalne): kontener wg `hiccup-images/DEV.md`.
Frontend DEV nie widzi tego backendu; do niego potrzebny jest [backend DEV](DEV.md).

## Testy

```bash
./gradlew test
```

Jedyny element, który wymaga Dockera: testy uruchamiają własne, tymczasowe bazy (Testcontainers).

## Typowe problemy

- **`Connection to localhost:5477 refused`:** nie działa `scripts/local-db.sh`.
- **Zajęty port 8080 lub 5477:** działa jeszcze DEV: `docker compose -f compose.dev.yaml down`.
