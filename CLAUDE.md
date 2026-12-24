# hiccup-backend

Backend aplikacji do nauki hiragany i słówek japońskich. Dokumentacja projektowa w `docs/`
(zacznij od `docs/00-przeglad.md`); dokumentację prowadzimy po polsku.

## Ustalenia, których trzymamy się bez ponownego pytania

- Java 25, Spring Boot 4.x, Hibernate 7 / Spring Data JPA, PostgreSQL.
- Gradle z Groovy DSL (`build.gradle`, `gradle/libs.versions.toml`), nie Kotlin DSL ani Maven.
- Flyway, nie Liquibase. Migracje w czystym SQL: `src/main/resources/db/migration/V<n>__<opis>.sql`.
  Wykonanych migracji nie edytujemy (sumy kontrolne): poprawka = nowa migracja.
- Nowe słówka, kategorie i postacie dodajemy skillem `dodaj-dane` (listy użytkownika w `dane/do-dodania/`),
  nie ręcznie pisanym SQL.
- `spring.jpa.hibernate.ddl-auto: validate`, `open-in-view: false`.
- Konfiguracja w YAML (`application.yml`).
- API-first: `api/hiccup-api.yaml` (OpenAPI 3.1) jest źródłem prawdy. Zmiana API zaczyna się od tego
  pliku; kontrolery implementują interfejsy generowane przez openapi-generator. Po zmianie kontraktu
  przypomnij, że frontend (`hiccup-frontend`) musi zsynchronizować swoją kopię.
- Logika quizu (wybór pytań, dystraktory, sprawdzanie) tylko w backendzie.
- Romaji: Hepburn jako zapis główny, Kunrei jako informacja zwrotna; długie samogłoski jako `ou`, `aa`
  (bez makronów).
- Pakiet główny `com.xzymon.hiccup`; pakiety wg funkcji: `catalog`, `quiz`, `progress`, `romaji`, `user`, `common`.
- Testy integracyjne na Testcontainers (PostgreSQL), nie H2.
- `docs/00-przeglad.md` jest wspólny z repozytorium frontendu: po zmianie przypomnij o skopiowaniu.
