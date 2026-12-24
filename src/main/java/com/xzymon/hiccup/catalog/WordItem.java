package com.xzymon.hiccup.catalog;

import java.util.List;
import java.util.Set;

/** Słowo albo zwrot w postaci używanej poza katalogiem; {@code translations} zaczyna się od głównego tłumaczenia. */
public record WordItem(int id, String kana, String romaji, String romajiKunrei, List<String> romajiAlt,
		List<String> translations, List<Integer> topicIds, int difficulty, String notes, boolean phrase,
		Set<Integer> kanaIds) {

	public String primaryTranslation() {
		return translations.getFirst();
	}

}
