# Hiccup: przegląd projektu

> **Dokument wspólny.** Ten sam plik leży w repozytoriach `hiccup-backend` i `hiccup-frontend`.
> Zmieniając go w jednym, skopiuj zmianę do drugiego.

## 1. Cel

Aplikacja do nauki **hiragany**, a potem **podstawowych słówek japońskich zapisanych hiraganą**.
Kanji na razie pomijamy. Chodzi o to, żeby sprawnie odczytywać znaki i rozumieć proste słowa.
Aplikacja śledzi postępy i pokazuje, co sprawia problemy (w tym: z czym konkretnie mylę dany znak).

## 2. Ćwiczenia

| Kod                | Pytanie                    | Odpowiedzi do wyboru                      |
|--------------------|----------------------------|-------------------------------------------|
| `ROMAJI_TO_KANA`   | sylaba w romaji (`ka`)     | 3–4 znaki hiragany (`か`, `が`, `ち`, …)   |
| `KANA_TO_ROMAJI`   | znak hiragany (`か`)       | 3–4 sylaby w romaji                       |
| `PL_TO_WORD`       | słowo po polsku (`kot`)    | 2–3 słowa w hiraganie (`ねこ`, `いぬ`, …)   |
| `WORD_TO_ROMAJI`   | słowo w hiraganie (`ねこ`)  | 2–3 zapisy w romaji (`neko`, `neto`, …)   |
| `WORD_TO_ROMAJI_TYPED` | słowo lub zwrot w hiraganie (`これ は ねこ です`) | brak: romaji (Hepburn) się **wpisuje** (`kore wa neko desu`) |
| `NAME_TO_ROMAJI_TYPED` | nazwisko i imię postaci z anime (`くろさき いちご`) | brak: romaji (Hepburn) się **wpisuje** (`Kurosaki Ichigo`) |

Przy wpisywaniu nie mają znaczenia wielkość liter, spacje i znak na końcu zdania; reszta zapisu musi być
zgodna z zasadami z punktu 3 (`susi` i `otosan` to błędy).

Słowa trafiają do ćwiczeń dopiero wtedy, gdy wszystkie ich znaki są już opanowane ("odblokowane").

Postacie z anime to osobne ćwiczenie z własnymi danymi (serie i postacie), niezależne od słówek. Kolejność jest
japońska: **najpierw nazwisko, potem imię**, i w tej samej trzeba wpisać odpowiedź. Odblokowują się tak jak słowa.
Po poprawnej odpowiedzi pokazujemy **obrazek postaci**; w katalogu jest dostępny po kliknięciu postaci.

## 3. Zasady zapisu romaji

- **Hepburn** jest zapisem głównym: tylko on pojawia się w pytaniach i opcjach do wyboru.
- **Kunrei** jest pokazywany po odpowiedzi, w informacji zwrotnej, **tylko gdy różni się** od Hepburna:

  | kana | Hepburn | Kunrei |
  |------|---------|--------|
  | し / ち / つ / ふ | shi / chi / tsu / fu | si / ti / tu / hu |
  | じ / ぢ / づ | ji / ji / zu | zi / zi / zu |
  | しゃ / ちゃ / じゃ | sha / cha / ja | sya / tya / zya |
  | ちかてつ | chikatetsu | tikatetu |

- **Długie samogłoski** znak po znaku, bez makronów (`ō`): `おとうさん` → `otousan`,
  `おかあさん` → `okaasan`, `くうき` → `kuuki`. Tak samo w Kunrei.
- **Małe `っ`** podwaja następną spółgłoskę: `きって` → `kitte`; przed `ち` w Hepburnie `tch`
  (`まっちゃ` → `matcha`, Kunrei `mattya`).
- **`ん` przed samogłoską lub `y`** z apostrofem: `きんえん` → `kin'en`.
- **Zwroty:** słowa rozdziela spacja, a partykuły `は`/`へ`/`を` stoją osobno i czyta się je `wa`/`e`/`o`:
  `すし を たべます` → `sushi o tabemasu` (przy wpisywaniu uznajemy też `wo`).

## 4. Architektura w skrócie

Dwa repozytoria połączone kontraktem OpenAPI:

| Repozytorium      | Technologie |
|-------------------|-------------|
| `hiccup-backend`  | Java 25, Spring Boot 4.x, Hibernate 7, PostgreSQL, Flyway (SQL), Gradle (Groovy DSL) |
| `hiccup-frontend` | Angular (najnowszy): standalone components, signals, Angular Material |

```mermaid
flowchart LR
    subgraph backend[hiccup-backend]
        yaml[api/hiccup-api.yaml<br/>źródło prawdy]
        be[interfejsy kontrolerów + DTO]
        yaml -->|openapi-generator: spring| be
    end
    subgraph frontend[hiccup-frontend]
        copy[api/hiccup-api.yaml<br/>kopia]
        fe[serwisy HTTP + modele TS]
        copy -->|openapi-generator: typescript-angular| fe
    end
    yaml -->|npm run api:sync| copy
```

**Kontrakt API (`api/hiccup-api.yaml`, OpenAPI 3.1, YAML):**
- Źródłem prawdy jest plik w `hiccup-backend`. Zmiany API zaczynają się od zmiany tego pliku
  (API-first), a potem implementacji w backendzie.
- `hiccup-frontend` trzyma **zatwierdzoną kopię** (żeby budował się bez backendu) i odświeża ją
  skryptem `npm run api:sync`. Rozbieżność kopii i oryginału widać w `git diff` po synchronizacji.
- Backend serwuje kontrakt pod `/hiccup-api.yaml` (i w Swagger UI).

**Najważniejsze ustalenia wspólne dla obu stron:**
- **Logika quizu jest w backendzie.** Backend przy starcie sesji wybiera elementy do ćwiczenia,
  dobiera błędne odpowiedzi i zwraca od razu wszystkie pytania. Frontend nie wie, która opcja jest
  poprawna, dopóki nie wyśle odpowiedzi: dowiaduje się z `AnswerResult`.
- Pytanie ma `answerMode`: `CHOICE` (odpowiedź w `optionId`) albo `TEXT` (odpowiedź w `text`, lista opcji
  jest pusta). Brak odpowiedzi = pytanie pominięte (liczone jako błąd).
- Frontend mierzy czas odpowiedzi (`responseMs`) i wysyła go razem z wyborem.
- **Obrazki postaci** serwuje osobny kontener (`hiccup-images`), pod tym samym originem jako `/images/`.
  Backend podaje tylko ścieżkę (`imagePath`), i to dopiero po odpowiedzi, bo nazwa pliku ją zdradza.
  Brak pliku albo wyłączony serwer obrazków nie może przeszkadzać w ćwiczeniu.
- Pole opcjonalne, którego nie ma w odpowiedzi, oznacza "brak wartości" (bez `null`).
- Błędy w formacie Problem Details (RFC 9457): 400 walidacja, 404 brak zasobu,
  409 pytanie już ma odpowiedź / sesja zakończona, 422 nie ma czego ćwiczyć.
- Logowanie: na start brak (jeden użytkownik z konfiguracji backendu). Później Spring Security
  z sesją w ciasteczku (HttpOnly) + CSRF; frontend i backend pod jednym originem (reverse proxy).

**Przebieg sesji:**

```mermaid
sequenceDiagram
    participant FE as Angular
    participant BE as Spring Boot
    participant DB as PostgreSQL
    FE->>BE: POST /api/sessions {typy ćwiczeń, liczba pytań, liczby opcji, zakres}
    BE->>DB: wybór elementów (powtórki, słabe, nowe) + dystraktory
    BE->>DB: INSERT quiz_session, question, question_option
    BE-->>FE: sesja + lista pytań z opcjami (bez oznaczenia poprawnej)
    loop każde pytanie
        FE->>BE: POST /api/sessions/{id}/questions/{qid}/answer {optionId albo text, responseMs}
        BE->>DB: UPDATE question, UPSERT user_progress
        BE-->>FE: wynik: poprawna?, która była poprawna, Hepburn + Kunrei, tłumaczenie
    end
    FE->>BE: POST /api/sessions/{id}/finish
    BE-->>FE: podsumowanie sesji
```

## 5. Endpointy

| Metoda | Ścieżka | Opis |
|--------|---------|------|
| GET  | `/api/kana` | lista znaków (filtr kategorii) |
| GET  | `/api/words` | lista słówek (filtr tematu / zawartego znaku) |
| GET  | `/api/topics` | tematy słówek |
| GET  | `/api/series` | serie anime |
| GET  | `/api/characters` | postacie z anime (filtr serii) |
| POST | `/api/sessions` | start sesji: zwraca wszystkie pytania z opcjami |
| GET  | `/api/sessions` | historia sesji (stronicowana) |
| GET  | `/api/sessions/{id}` | stan sesji (wznowienie; pytania z odpowiedzią mają `result`) |
| POST | `/api/sessions/{id}/questions/{qid}/answer` | odpowiedź: wynik + informacja zwrotna |
| POST | `/api/sessions/{id}/finish` | zakończenie sesji: podsumowanie |
| GET  | `/api/sessions/{id}/summary` | podsumowanie (także trwającej sesji) |
| GET  | `/api/progress/summary` | ogólny postęp |
| GET  | `/api/progress/kana` | stan każdego znaku (mapa opanowania na tabeli gojūon) |
| GET  | `/api/progress/words` | stan słówek |
| GET  | `/api/progress/characters` | stan postaci z anime |
| GET  | `/api/progress/confusions` | najczęstsze pomyłki (`nu`: wybrane `め` zamiast `ぬ`, 7×) |

Szczegóły (pola, walidacja, kody błędów): `api/hiccup-api.yaml`.

## 6. Porty na komputerze

Wszystkie porty całej grupy `hiccup-*` (backend, frontend, obrazki), dostępne tylko z tego komputera (`127.0.0.1`):

| Port | PROD | TEST | DEV | LOCAL |
|------|------|------|-----|-------|
| 4200 | – | – | frontend | frontend |
| 5477 | – | – | baza | baza (bez kontenera) |
| 8080 | – | – | backend | backend (bez kontenera) |
| 8086 | frontend | – | – | – |
| 8087 | backend | – | – | – |
| 8088 | – | – | obrazki | obrazki (kontener DEV) |
| 8096 | – | frontend | – | – |
| 8097 | – | backend | – | – |

- Baza i obrazki w PROD i TEST nie mają portu na komputerze: widać je tylko w sieci Dockera.
- Po restarcie komputera sam wstaje tylko PROD (8086, 8087). Pozostałe porty są zajęte dopiero po uruchomieniu wariantu.
- DEV i LOCAL używają tych samych portów, więc działają zamiennie; kontener z obrazkami jest dla nich wspólny.
- Porty PROD można zmienić w `.env`: `HICCUP_PORT` w backendzie, `HICCUP_FE_PORT` we frontendzie.
- Porty są ustawione w plikach `compose.*.yaml`; po ich zmianie popraw też tę tabelę.

## 7. Kolejność prac

1. Backend: szkielet, Flyway (schemat + kana), `RomajiConverter` z testami, katalog.
2. Backend: quiz dla znaków (`ROMAJI_TO_KANA`, `KANA_TO_ROMAJI`) + zapis postępu.
3. Frontend: szkielet, wygenerowany klient, ekrany ustawień, pytań i podsumowania dla znaków.
4. Słówka: dane, odblokowywanie, ćwiczenia `PL_TO_WORD` i `WORD_TO_ROMAJI` (oba repozytoria).
5. Ekrany postępu: mapa opanowania, pomyłki, pulpit z powtórkami.
6. Logowanie i wdrożenie (reverse proxy przed frontendem i backendem).
