# hiccup-backend

Backend aplikacji **Hiccup** do nauki hiragany i podstawowych słówek japońskich.
Java 25, Spring Boot 4.x, Hibernate 7, PostgreSQL, Flyway (SQL), Gradle (Groovy DSL), REST API wg OpenAPI 3.1.

Frontend: osobne repozytorium `hiccup-frontend`.

## Dokumentacja

- [docs/00-przeglad.md](docs/00-przeglad.md): cel, ćwiczenia, zasady romaji, ustalenia wspólne z frontendem
- [docs/01-baza-danych.md](docs/01-baza-danych.md): schemat bazy danych
- [docs/02-architektura-backend.md](docs/02-architektura-backend.md): architektura, pakiety, Flyway, konfiguracja
- [api/hiccup-api.yaml](api/hiccup-api.yaml): kontrakt API (źródło prawdy)

## Uruchomienie

Szczegóły (sama baza, WAR, zmienne środowiskowe, problemy): [RUNNING.md](RUNNING.md).
Wdrożenie nowej wersji na produkcję: [DEPLOYMENT.md](DEPLOYMENT.md).
Dodawanie słówek i postaci z anime: [dane/README.md](dane/README.md).

Potrzebny jest Docker (PostgreSQL z `compose.yaml` i testy). JDK 25 Gradle pobierze sam.

```bash
./gradlew bootRun
# API: http://localhost:8080/api, Swagger UI: http://localhost:8080/swagger-ui.html

./gradlew test
```
