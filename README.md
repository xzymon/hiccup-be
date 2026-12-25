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

| Wariant | Do czego | Dane | API |
|---------|----------|------|-----|
| [PROD](PROD.md) | używanie aplikacji | trwałe | http://localhost:8087/api |
| [TEST](TEST.md) | próba nowej wersji na kopii PROD | kopia PROD, trwałe | http://localhost:8097/api |
| [DEV](DEV.md) | praca nad kodem w kontenerach | od zera, znikają | http://localhost:8080/api |
| [LOCAL](LOCAL.md) | praca nad kodem bez kontenerów | od zera, znikają | http://localhost:8080/api |

PROD, TEST i jeden z wariantów DEV/LOCAL mogą działać równocześnie.
Wszystkie zajmowane porty: [docs/00-przeglad.md](docs/00-przeglad.md#6-porty-na-komputerze).

Testy: `./gradlew test` (wymagany Docker).
Dodawanie słówek i postaci z anime: [dane/README.md](dane/README.md).
