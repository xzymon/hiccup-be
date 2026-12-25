# Hiccup: architektura backendu

Przegląd projektu, zasady romaji i ustalenia wspólne z frontendem: [00-przeglad.md](00-przeglad.md).
Schemat bazy: [01-baza-danych.md](01-baza-danych.md). Kontrakt API: [`api/hiccup-api.yaml`](../api/hiccup-api.yaml).

## 1. Stos technologiczny

| Warstwa    | Wybór | Uwagi |
|------------|-------|-------|
| Język      | Java 25 (LTS) | ostatnie LTS; nowsza wersja nie-LTS tylko jeśli będzie potrzebna |
| Framework  | Spring Boot 4.x (najnowsza stabilna) | dokładną wersję sprawdzić przy generowaniu projektu na start.spring.io |
| ORM        | Hibernate 7 (przez Spring Data JPA) | `ddl-auto: validate`, schemat zarządzany przez migracje |
| Migracje   | Flyway | pliki SQL (patrz 4.5) |
| Baza       | PostgreSQL (najnowszy stabilny) | w Dockerze; w wariancie LOCAL tymczasowa, bez kontenera |
| Kontrakt API | OpenAPI 3.1, plik YAML | **API-first**: najpierw YAML, z niego generowany kod |
| Konfiguracja | `application.yml` + profile (`dev`, `test`) | |
| Build      | Gradle (Groovy DSL, `build.gradle`) | wersje zależności w `gradle/libs.versions.toml`, Gradle Wrapper w repo |
| Testy      | JUnit 5, AssertJ, Testcontainers (PostgreSQL) | testy integracyjne na prawdziwym Postgresie, nie H2 |

## 2. Struktura repozytorium

```
hiccup-backend/
├── api/
│   └── hiccup-api.yaml        # kontrakt OpenAPI 3.1: ŹRÓDŁO PRAWDY (frontend trzyma kopię)
├── docs/                      # analizy
├── gradle/libs.versions.toml
├── src/main/java/com/xzymon/hiccup/...
├── src/main/resources/
│   ├── application.yml
│   └── db/migration/          # Flyway (SQL)
├── src/test/java/...
├── dane/                      # listy słówek i postaci do dodania (patrz 4.5)
├── .claude/skills/dodaj-dane/ # generator migracji z tych list
├── build.gradle
├── settings.gradle
├── compose.dev.yaml           # DEV: baza w pamięci + aplikacja
├── compose.test.yaml          # TEST: jak PROD, na kopii danych
├── scripts/                   # baza dla LOCAL, tworzenie TEST z PROD
├── Dockerfile                # obraz aplikacji (budowanie w kontenerze)
├── compose.prod.yaml         # PROD: baza + gotowy obraz aplikacji
├── CLAUDE.md
└── README.md
```

## 3. Kontrakt API po stronie backendu

- Plugin Gradle `org.openapi.generator` (generator `spring`, `interfaceOnly=true`, `useJakartaEe=true`,
  `useSpringBoot3=true` lub odpowiednik dla Boot 4; sprawdzić w dokumentacji generatora przy konfiguracji),
  `inputSpec = "$rootDir/api/hiccup-api.yaml"`.
- Generuje interfejsy (`CatalogApi`, `QuizApi`, `ProgressApi`, wg tagów kontraktu) i klasy DTO
  do `build/generated/openapi` (dołączone do `sourceSets.main`, a `compileJava` zależy od zadania
  `openApiGenerate`). My piszemy tylko kontrolery, które je implementują. Zmiana w YAML bez zmiany
  kodu = błąd kompilacji, więc kontrakt i implementacja nie mogą się rozjechać.
- `processResources` kopiuje `api/hiccup-api.yaml` do `static/`, więc backend serwuje kontrakt pod
  `/hiccup-api.yaml`. Swagger UI (springdoc) pokazuje **ten plik** zamiast dokumentacji generowanej z kodu.
  Frontend może pobrać kontrakt z działającego backendu (`npm run api:sync`).
- **Zmiana API:** najpierw `api/hiccup-api.yaml`, potem implementacja, potem informacja dla frontendu
  (synchronizacja kopii). Zmiany niekompatybilne wstecz (usunięcie pola, zmiana typu) podnoszą
  `info.version`.

**Dlaczego logika quizu jest w backendzie:** statystyki i analiza pomyłek są wiarygodne tylko wtedy,
gdy zapis pytania, pokazanych opcji i odpowiedzi odbywa się w jednym miejscu, a dobór pytań
i dystraktorów korzysta z historii w bazie. Wszystkie pytania sesji powstają przy jej starcie
(np. 20): to prostsze niż generowanie na bieżąco, a kolejna sesja i tak uwzględni pomyłki z poprzedniej.
Dlatego pytanie (`question`) istnieje w bazie przed odpowiedzią, a kolumny odpowiedzi są puste do czasu
jej udzielenia.

## 4. Implementacja

### 4.1 Pakiety: podział według funkcji, nie warstw

```
com.xzymon.hiccup
├── HiccupApplication.java
├── catalog/                 # dane słownikowe (tylko odczyt)
│   ├── api/                 # CatalogController (implementuje wygenerowany interfejs)
│   ├── domain/              # encje: Kana, KanaSimilarity, Word, WordTranslation, WordKana, Topic
│   ├── repository/          # Spring Data JPA
│   └── CatalogService.java
├── quiz/                    # sesje, generowanie pytań, sprawdzanie odpowiedzi
│   ├── api/                 # SessionController
│   ├── domain/              # QuizSession, Question, QuestionOption
│   ├── generator/           # ItemSelector, DistractorStrategy (+ implementacje), RomajiMutator
│   ├── repository/
│   └── QuizService.java
├── progress/                # postęp, powtórki (Leitner), analiza pomyłek
│   ├── api/                 # ProgressController
│   ├── domain/              # UserProgress
│   ├── repository/          # w tym zapytania natywne / projekcje do statystyk
│   ├── LeitnerScheduler.java
│   └── ProgressService.java
├── romaji/                  # konwersja kana → romaji (Hepburn i Kunrei), っ, ん, yōon
│   └── RomajiConverter.java
├── user/                    # AppUser, CurrentUserProvider
└── common/                  # obsługa błędów (ProblemDetail), konfiguracja, mapowanie
```

Zasady:
- Kontroler implementuje wygenerowany interfejs i tylko tłumaczy DTO ↔ wywołanie serwisu.
- Encje JPA nie wychodzą poza serwisy; mapowanie encja → DTO w osobnych mapperach (MapStruct albo
  ręcznie, kodu jest mało).
- Moduły rozmawiają przez serwisy, np. `QuizService` po odpowiedzi woła `ProgressService.record(...)`.
  Można to później zamienić na zdarzenie (`ApplicationEventPublisher`), jeśli zrobi się tłoczno.
- `RomajiConverter` to czysta logika bez Springa i bazy: dobrze nadaje się na testy jednostkowe
  (`きって` → `kitte`, `まっちゃ` → `matcha`/`mattya`, `きんえん` → `kin'en`). Używa go też skrypt seedu
  do generowania i sprawdzania romaji słówek.

### 4.2 Generowanie pytań

1. **Wybór elementów** (`ItemSelector`), w kolejności priorytetu:
   elementy z `next_due_at <= now()` → elementy o niskiej skuteczności → nowe elementy
   (znaki wg `sort_order`; słowa tylko odblokowane, czyli złożone ze znanych znaków).
2. **Dystraktory** (`DistractorStrategy`, jedna implementacja na rodzaj: `SimilarKana`, `SameRow`,
   `Random`, `SameTopicWord`, `RomajiMutation`). Każda opcja dostaje `distractor_kind`.
   Rodzaje: podobny znak = `SIMILAR`, ten sam rząd lub samogłoska = `SAME_ROW`, słowo z tego samego
   tematu = `SIMILAR`, zmienione romaji = `GENERATED`. Opcje, które też byłyby poprawne (`じ`/`ぢ`,
   słowa o wspólnym tłumaczeniu), są odrzucane.
3. Losowa kolejność opcji, zapis w bazie, zwrot DTO.

**Opanowanie:** znak jest opanowany od pudełka `learned-box` w `KANA_TO_ROMAJI` (ta sama reguła odblokowuje
słowa), słowo wtedy, gdy osiągnęło je w obu ćwiczeniach z wyborem (`PL_TO_WORD`, `WORD_TO_ROMAJI`), a zwrot
we wpisywaniu. Elementy opanowane, które nie czekają
na powtórkę, nie trafiają do sesji.

**Wpisywanie** (`WORD_TO_ROMAJI_TYPED`): pytanie nie ma opcji, a `TypedRomaji` porównuje tekst
z `word.romaji` i `word.romaji_alt`, pomijając wielkość liter, spacje i znak na końcu.
`NAME_TO_ROMAJI_TYPED` działa tak samo, ale na postaciach z anime (`ItemKind.CHARACTER`, własne tabele i zakres
`seriesIds`), więc można je rozwijać niezależnie od słówek.

**Obrazki postaci** serwuje osobny kontener (`hiccup-images`). Backend zna tylko ścieżkę
(`anime_character.image_path`) i nie sprawdza, czy plik istnieje. Podaje ją w katalogu i w informacji zwrotnej,
nigdy w pytaniu bez odpowiedzi, bo nazwa pliku zdradza zapis w romaji.

Losowość przez wstrzykiwany `RandomGenerator`, żeby w testach dało się ustawić ziarno.

### 4.3 Hibernate: na co uważać

- `spring.jpa.open-in-view: false`; relacje `LAZY`; pobieranie z `JOIN FETCH` / `@EntityGraph`, gdzie potrzebne.
- Enumy PostgreSQL ↔ Java: `@Enumerated(EnumType.STRING)` + `@JdbcType(PostgreSQLEnumJdbcType.class)`.
- Kolumny `text[]` (`romaji_alt`, `exercise_types`) i `jsonb` (`config`, `settings`) Hibernate 6+/7
  mapuje natywnie (`@JdbcTypeCode(SqlTypes.ARRAY)` / `SqlTypes.JSON`), bez dodatkowych bibliotek.
- Statystyki (pomyłki, mapa cieplna) jako zapytania natywne lub JPQL z projekcją na rekordy Javy,
  a nie przez ładowanie encji.
- Dane słownikowe prawie się nie zmieniają: cache Springa (`@Cacheable`) w `CatalogService` wystarczy.

### 4.4 Konfiguracja (`application.yml`)

```yaml
spring:
  application:
    name: hiccup
  datasource:
    url: jdbc:postgresql://localhost:5477/hiccup
    username: hiccup
    password: ${DB_PASSWORD:hiccup}
  jpa:
    open-in-view: false
    hibernate:
      ddl-auto: validate
  flyway:
    locations: classpath:db/migration
  jackson:
    default-property-inclusion: non_null # brak pola = brak wartości

hiccup:
  user:
    default-username: me     # tryb jednego użytkownika (patrz 4.6)
  quiz:
    default-question-count: 20
    leitner-intervals: [0d, 1d, 3d, 7d, 14d, 30d]
    learned-box: 2           # od tego pudełka element jest opanowany
    weak-accuracy: 0.7       # poniżej tej skuteczności element jest słaby

springdoc:
  swagger-ui:
    url: /hiccup-api.yaml    # Swagger UI pokazuje kontrakt, a nie dokumentację generowaną z kodu
```

### 4.5 Migracje i dane startowe

**Flyway**, migracje w czystym SQL (PostgreSQL), więc enumy, `CHECK` i indeksy częściowe zapisujemy wprost:

```
src/main/resources/db/migration/
├── V1__schema.sql           # DDL z 01-baza-danych.md
├── V2__kana.sql             # 46 podstawowych + dakuten + handakuten + yōon
├── V3__kana_similarity.sql  # pary łatwe do pomylenia
├── V4__words_basic.sql      # pierwsza paczka słówek (+ tematy, tłumaczenia, word_kana)
├── V5__typed_exercise_type.sql       # nowa wartość enuma (musi być w osobnej migracji)
├── V6__typed_answers_and_phrases.sql # question.answer_text, word.is_phrase
├── V7__phrases_basic.sql    # pierwsza paczka zwrotów
├── V8__name_exercise_type.sql        # nowa wartość enuma
├── V9__anime_characters.sql # serie i postacie, character_id w question i user_progress
├── V10__characters_basic.sql # Bleach, Jujutsu Kaisen, Youkoso
├── V11__character_image.sql  # ścieżki obrazków postaci
└── V12__….sql               # od tego numeru paczki z `dane/dodane/` (ta sama nazwa pliku)
```

- Jedna migracja = jedna logiczna zmiana; nazwa `V<n>__<opis>.sql`.
- Migracji już wykonanych nie edytujemy (Flyway pilnuje sum kontrolnych): poprawka = nowa migracja.
- Kolejne paczki słówek i postaci to kolejne pliki, generowane z list `.txt` skillem `/dodaj-dane`
  (wytyczne: [dane/README.md](../dane/README.md)). `word_kana` wypełnia zapytanie z końca `V4__words_basic.sql`
  (pomija słowa już rozbite, więc można je powtórzyć). Małe `っ` nie jest osobnym elementem nauki
  i nie trafia do `word_kana`.
- `SeedDataIT` sprawdza `RomajiConverter`em, czy `romaji`, `romaji_kunrei` i `word_kana` każdego słowa
  zgadzają się z jego znakami.
- `を` ma w słowniku romaji `wo` (Kunrei `o`), żeby w pytaniach odróżniało się od `お`.

### 4.6 Użytkownik i bezpieczeństwo

- **Etap 1 (MVP):** bez logowania. `CurrentUserProvider` zwraca użytkownika z konfiguracji
  (`hiccup.user.default-username`), aplikacja działa lokalnie. Schemat i API są już "per użytkownik",
  więc później zmienia się tylko implementacja `CurrentUserProvider`.
- **Etap 2 (gdy aplikacja trafi na serwer):** Spring Security, logowanie formularzem i sesja
  w ciasteczku (HttpOnly) + ochrona CSRF, którą Angular `HttpClient` obsługuje automatycznie.
  Przy jednym froncie i jednym backendzie to prostsze i bezpieczniejsze niż JWT.

## 5. Uruchomienie lokalne

```bash
scripts/local-db.sh   # tymczasowy PostgreSQL, osobny terminal
./gradlew bootRun
# → API: http://localhost:8080/api, Swagger UI: http://localhost:8080/swagger-ui.html
```

Szczegóły: [LOCAL.md](../LOCAL.md), w kontenerach: [DEV.md](../DEV.md). W obu wariantach baza po zatrzymaniu znika.

## 6. Wdrożenie

Backend działa produkcyjnie jako dwa kontenery z `compose.prod.yaml`: PostgreSQL i aplikacja z gotowego
obrazu `hiccup-backend` (instrukcja: [PROD.md](../PROD.md)). Nową wersję sprawdzamy najpierw na kopii danych: [TEST.md](../TEST.md).

Frontend i backend są w osobnych repozytoriach i budowane osobno. Oba są pod **jednym originem**:
nginx z obrazu frontendu serwuje statyczny build Angulara i przekazuje `/api/**` do backendu.
Dzięki temu nie trzeba konfigurować CORS, a sesja w ciasteczku (etap 2 logowania) działa bez kombinowania.

Jeśli kiedyś frontend miałby być pod innym originem, backend potrzebuje konfiguracji CORS
(`allowCredentials` + jawna lista originów) i ciasteczek `SameSite=None; Secure`.

## 7. Kolejność prac (backend)

1. Szkielet projektu (Gradle, Spring Boot), generowanie kodu z kontraktu.
2. Flyway: schemat + kana + pary podobnych znaków.
3. `RomajiConverter` z testami jednostkowymi.
4. Katalog: `/api/kana`, `/api/words`, `/api/topics`.
5. Quiz dla znaków (`ROMAJI_TO_KANA`, `KANA_TO_ROMAJI`) + zapis postępu (Leitner).
6. Słówka: dane, `word_kana`, odblokowywanie, `PL_TO_WORD`, `WORD_TO_ROMAJI` (mutacje romaji).
7. Endpointy postępu: podsumowanie, stan znaków i słów, pomyłki.
8. Logowanie (etap 2).
