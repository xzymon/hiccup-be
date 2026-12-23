package com.xzymon.hiccup.quiz.generator;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import com.xzymon.hiccup.romaji.RomajiConverter;

/**
 * Błędne zapisy romaji słowa. Zmiany robimy w hiraganie, a dopiero wynik zamieniamy na romaji, więc każdy
 * zapis wygląda wiarygodnie: {@code ねこ} → {@code れこ} → {@code reko}.
 */
public final class RomajiMutator {

	private static final String VOWELS = "aiueo";
	private static final String DOUBLED_AFTER_SMALL_TSU = "kstp";

	private RomajiMutator() {
	}

	/**
	 * @param replacements znaki, którymi można zastąpić podany (podobne, z dakuten itp.)
	 * @return zapisy różne od poprawnego, bez powtórzeń
	 */
	public static List<String> mutations(String kana, Function<String, List<String>> replacements) {
		List<String> tokens = RomajiConverter.split(kana);
		List<List<String>> variants = new ArrayList<>();
		for (int i = 0; i < tokens.size(); i++) {
			String token = tokens.get(i);
			if (token.equals(RomajiConverter.SMALL_TSU)) {
				variants.add(without(tokens, i));
				continue;
			}
			for (String replacement : replacements.apply(token)) {
				List<String> changed = new ArrayList<>(tokens);
				changed.set(i, replacement);
				variants.add(changed);
			}
			if (isLongVowelMark(tokens, i)) {
				variants.add(without(tokens, i));
			}
			else if (canBeLengthened(tokens, i)) {
				variants.add(with(tokens, i + 1, "う"));
			}
			if (canBeDoubled(tokens, i)) {
				variants.add(with(tokens, i, RomajiConverter.SMALL_TSU));
			}
		}
		String correct = RomajiConverter.toHepburn(kana);
		Set<String> result = new LinkedHashSet<>();
		for (List<String> variant : variants) {
			if (isPronounceable(variant)) {
				result.add(RomajiConverter.toHepburn(String.join("", variant)));
			}
		}
		result.remove(correct);
		return List.copyOf(result);
	}

	/** {@code う} po o/u ({@code がっこう}) albo powtórzona samogłoska ({@code おかあさん}). */
	private static boolean isLongVowelMark(List<String> tokens, int i) {
		if (i == 0 || tokens.get(i - 1).equals(RomajiConverter.SMALL_TSU)) {
			return false;
		}
		String current = romaji(tokens.get(i));
		char previousVowel = lastChar(romaji(tokens.get(i - 1)));
		return current.length() == 1 && VOWELS.contains(current)
				&& (current.charAt(0) == previousVowel || current.equals("u") && previousVowel == 'o');
	}

	/** Dodanie {@code う} po sylabie na o/u, po której nie ma już samogłoski. */
	private static boolean canBeLengthened(List<String> tokens, int i) {
		char vowel = lastChar(romaji(tokens.get(i)));
		if (vowel != 'o' && vowel != 'u') {
			return false;
		}
		if (i + 1 == tokens.size()) {
			return true;
		}
		String next = tokens.get(i + 1);
		return next.equals(RomajiConverter.SMALL_TSU) || VOWELS.indexOf(romaji(next).charAt(0)) < 0;
	}

	private static boolean canBeDoubled(List<String> tokens, int i) {
		if (i == 0) {
			return false;
		}
		String previous = tokens.get(i - 1);
		return !previous.equals(RomajiConverter.SMALL_TSU) && !previous.equals("ん")
				&& DOUBLED_AFTER_SMALL_TSU.indexOf(romaji(tokens.get(i)).charAt(0)) >= 0;
	}

	/** Po {@code っ} musi stać spółgłoska (inna niż {@code ん}). */
	private static boolean isPronounceable(List<String> tokens) {
		for (int i = 1; i < tokens.size(); i++) {
			if (tokens.get(i - 1).equals(RomajiConverter.SMALL_TSU) && (tokens.get(i).equals("ん")
					|| VOWELS.indexOf(romaji(tokens.get(i)).charAt(0)) >= 0)) {
				return false;
			}
		}
		return true;
	}

	private static List<String> without(List<String> tokens, int index) {
		List<String> changed = new ArrayList<>(tokens);
		changed.remove(index);
		return changed;
	}

	private static List<String> with(List<String> tokens, int index, String token) {
		List<String> changed = new ArrayList<>(tokens);
		changed.add(index, token);
		return changed;
	}

	private static String romaji(String token) {
		return RomajiConverter.toHepburn(token);
	}

	private static char lastChar(String text) {
		return text.charAt(text.length() - 1);
	}

}
