# Uruchamianie

## Wymagania

- Docker z Docker Compose (baza danych i testy integracyjne).
- Dowolne JDK 17+ do uruchomienia Gradle. JDK 25, na którym działa aplikacja, Gradle pobierze sam.

## Development: wszystko naraz

```bash
./gradlew bootRun
```

Uruchamia bazę z `compose.yaml`, wykonuje migracje Flyway i startuje aplikację.
`Ctrl+C` zatrzymuje aplikację i bazę; dane zostają w wolumenie Dockera.

| Co | Adres |
|----|-------|
| API | http://localhost:8080/api |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Kontrakt OpenAPI | http://localhost:8080/hiccup-api.yaml |
| PostgreSQL | `localhost:5477` |

Szybkie sprawdzenie, czy działa:

```bash
curl http://localhost:8080/api/topics
```

## Tryb produkcyjny: dwa gotowe kontenery

`compose.prod.yaml` uruchamia bazę i aplikację z gotowego obrazu. Potrzebny jest tylko Docker.

**Jednorazowo:** ustaw hasło do bazy i zbuduj obraz.

```bash
cp .env.example .env                 # i wpisz HICCUP_DB_PASSWORD
docker build -t hiccup-backend .
```

**Na co dzień**, bez budowania:

```bash
docker compose -f compose.prod.yaml up -d --wait   # start obu kontenerów
docker compose -f compose.prod.yaml logs -f app    # logi aplikacji
docker compose -f compose.prod.yaml down           # zatrzymanie, dane zostają
```

Kontenery wstają też same po restarcie Dockera, dopóki nie zatrzymasz ich przez `down`.

**Nowa wersja aplikacji:** ponownie `docker build -t hiccup-backend .`, a potem `up -d --wait`.
Migracje bazy wykonają się przy starcie.

- Aplikacja odpowiada pod `http://localhost:8087`, tylko z tego komputera, bo nie ma jeszcze logowania.
  Inny port: `HICCUP_PORT` w `.env`.
- Baza nie ma portu na hoście. Dostęp:
  `docker compose -f compose.prod.yaml exec postgres psql -U hiccup hiccup`.
- To **osobna baza** niż deweloperska (`compose.yaml`): postępy się nie mieszają.
- `HICCUP_DB_PASSWORD` działa tylko przy tworzeniu bazy; późniejsza zmiana w `.env` nie zmieni hasła
  w istniejącej bazie i aplikacja się nie połączy.
- `down -v` **kasuje bazę** razem z postępami w nauce.
- `bootRun` używa portu 8080, więc może działać równocześnie z trybem produkcyjnym.

## Sama baza (development)

```bash
docker compose up -d --wait   # start
docker compose stop           # zatrzymanie, dane zostają
docker compose logs postgres  # logi
```

Jeśli baza już działa, `bootRun` jej użyje i nie zatrzyma jej po zakończeniu.

Połączenie z hosta:

| Parametr | Wartość |
|----------|---------|
| host, port | `localhost`, `5477` (w kontenerze 5432) |
| baza | `hiccup` |
| użytkownik | `hiccup` |
| hasło | `hiccup` albo wartość `DB_PASSWORD` |

```bash
psql -h localhost -p 5477 -U hiccup hiccup
# bez psql na hoście:
docker compose exec postgres psql -U hiccup hiccup
```

**Baza od zera** (kasuje wszystkie dane, także postępy w nauce):

```bash
docker compose down -v
```

Schemat i słownik odtworzą się przy następnym starcie aplikacji.

## Aplikacja bez Gradle

Zbudowany plik WAR nie uruchamia bazy sam, więc trzeba ją najpierw włączyć. Potrzebna jest Java 25.

```bash
docker compose up -d --wait
./gradlew bootWar
java -jar build/libs/hiccup-0.0.1-SNAPSHOT.war
```

## Ustawienia przez zmienne środowiskowe

| Zmienna | Domyślnie | Opis |
|---------|-----------|------|
| `DB_PASSWORD` | `hiccup` | hasło do bazy; używa go też `compose.yaml`, ale tylko przy tworzeniu nowej bazy |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5477/hiccup` | adres bazy (przy `bootRun` ma pierwszeństwo baza z `compose.yaml`) |
| `SERVER_PORT` | `8080` | port aplikacji, np. `SERVER_PORT=8081 ./gradlew bootRun` |

## Testy

```bash
./gradlew test
```

Testy uruchamiają własne, tymczasowe bazy (Testcontainers). Nie potrzebują bazy z `compose.yaml`
i nie zmieniają jej danych.

## Typowe problemy

- **Zajęty port 5477:** zmień lewą stronę `'5477:5432'` w `compose.yaml` oraz port w `application.yml`.
- **Zajęty port 8080:** ustaw `SERVER_PORT`.
- **Błąd logowania do bazy po zmianie `DB_PASSWORD`:** istniejąca baza ma nadal stare hasło. Przywróć je
  albo utwórz bazę od zera.
