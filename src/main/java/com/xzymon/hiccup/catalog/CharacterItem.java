package com.xzymon.hiccup.catalog;

import java.util.Set;

/**
 * Postać z anime w postaci używanej poza katalogiem. Romaji ma kolejność japońską: nazwisko, potem imię.
 *
 * @param familyKana nazwisko; null, gdy postać ma tylko imię
 * @param imagePath ścieżka na serwerze obrazków; null, gdy postać nie ma obrazka
 */
public record CharacterItem(int id, SeriesItem series, String familyKana, String givenKana, String romaji,
		String romajiKunrei, String imagePath, Set<Integer> kanaIds) {

	/** Nazwisko i imię rozdzielone spacją. */
	public String kana() {
		return familyKana == null ? givenKana : familyKana + " " + givenKana;
	}

}
