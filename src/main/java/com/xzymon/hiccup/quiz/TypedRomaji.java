package com.xzymon.hiccup.quiz;

import java.text.Normalizer;
import java.util.Collection;
import java.util.Locale;

/**
 * Sprawdzanie wpisanego romaji. Zapis musi być zgodny z Hepburnem (albo z dopuszczonym wariantem),
 * ale nie karzemy za wielkość liter, spacje, rodzaj apostrofu ani znak na końcu zdania.
 */
final class TypedRomaji {

	private TypedRomaji() {
	}

	/** Ujednolicona postać do zapisania; null, gdy nic nie wpisano. */
	static String clean(String text) {
		if (text == null) {
			return null;
		}
		// NFKC: litery o pełnej szerokości z japońskiej klawiatury → zwykłe
		String cleaned = Normalizer.normalize(text, Normalizer.Form.NFKC)
				.toLowerCase(Locale.ROOT)
				.replaceAll("[’‘`´]", "'")
				.replaceAll("\\s+", " ")
				.replaceAll("[ .!?。]+$", "")
				.strip();
		return cleaned.isEmpty() ? null : cleaned;
	}

	static boolean matches(String cleaned, Collection<String> accepted) {
		String answer = withoutSpaces(cleaned);
		return accepted.stream().anyMatch(a -> withoutSpaces(a.toLowerCase(Locale.ROOT)).equals(answer));
	}

	private static String withoutSpaces(String text) {
		return text.replace(" ", "");
	}

}
