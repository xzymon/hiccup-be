# Dodawanie słówek i postaci

1. Zapisz listę jako plik `.txt` w `dane/do-dodania/` (nazwa dowolna, np. `ubrania.txt`).
2. Napisz do Claude Code w tym projekcie: **`/dodaj-dane`** (albo po prostu „dodaj nowe dane”).
3. Przejrzyj tabelkę, którą dostaniesz. Gotowa migracja będzie w `src/main/resources/db/migration/`.

Dane pojawią się w aplikacji po jej ponownym uruchomieniu, a na produkcji po wdrożeniu
([DEPLOYMENT.md](../DEPLOYMENT.md)). Przerobiona lista trafia do `dane/dodane/`.

## Jak pisać listę

```
[słówka: ubrania]
buty
czapka
kimono
kasa = parasol

[słówka: jedzenie]
herbata
tamago

[postacie: Naruto]
Uzumaki Naruto
Haruno Sakura
```

- **Nagłówek** `[słówka: nazwa kategorii]` albo `[postacie: nazwa serii]` dotyczy wszystkiego poniżej, aż do następnego.
- **Nowa kategoria lub seria** powstaje sama, gdy użyjesz nazwy, której jeszcze nie ma. Istniejącą wpisz tak samo jak
  dotąd (wielkość liter nie ma znaczenia).
- **Jeden wpis w linii**, po polsku albo w romaji. Możesz mieszać.
- W jednym pliku może być wiele sekcji.

To wystarczy. Reszta jest opcjonalna:

| Chcę… | Piszę |
|-------|-------|
| podać oba zapisy (romaji zawsze z lewej) | `kutsu = buty` |
| podać kilka znaczeń (pierwsze jest główne) | `hashi = most, pałeczki` |
| dodać zwrot z kilku słów | `kutsu o kudasai` albo `poproszę buty` |
| dodać słowo do dwóch kategorii | `[słówka: ubrania, zakupy]` |
| nie wybierać kategorii | samo `[słówka]`: Claude dobierze istniejącą |
| zanotować coś dla siebie lub Claude'a | `# komentarz` |

## Warto wiedzieć

- **Oba zapisy** podaj, gdy wpis można przeczytać i po polsku, i po japońsku (`kasa`, `para`) albo gdy zależy Ci na
  konkretnym słowie. W pozostałych przypadkach Claude dobierze odpowiednik sam.
- **Długie samogłoski** zapisujemy jako `ou`, `uu`, `aa` (`gakkou`, `Satou`). Jeśli o nich zapomnisz, Claude poprawi.
- **Postacie:** najpierw nazwisko, potem imię. Samo imię też może być (`Nezuko`).
- **Powtórki** nie szkodzą: słowo, które już jest, zostanie pominięte albo dostanie tylko nową kategorię lub znaczenie.
- **Katakana** nie jest jeszcze obsługiwana, więc słowa takie jak `terebi` czy `koohii` zostaną pominięte.
- **Obrazki postaci** wrzucasz sam do `hiccup-images`; nazwy plików dostaniesz w podsumowaniu,
  a Claude dopisze je też do `README.md` w tamtym katalogu (dla nowej serii założy też folder).

Dotychczasowe kategorie: zwierzęta, jedzenie, rodzina, liczby, przyroda, dom, miasto, ludzie i ciało, czas, zwroty, emocje, kolory.
Serie: Bleach, Jujutsu Kaisen, Youkoso, Saiki.
