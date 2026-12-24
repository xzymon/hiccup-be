package com.xzymon.hiccup.romaji;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Hiragana → romaji (Hepburn i Kunrei) wg zasad z docs/00-przeglad.md: długie samogłoski znak po znaku,
 * podwajanie po {@code っ} ({@code tch} w Hepburnie), apostrof po {@code ん} przed samogłoską i {@code y}.
 * W zwrotach słowa rozdziela spacja, a osobno stojące {@code は}, {@code へ}, {@code を} to partykuły
 * ({@code wa}, {@code e}, {@code o}).
 */
public final class RomajiConverter {

	public static final String SMALL_TSU = "っ";
	private static final String N = "ん";
	private static final String VOWELS = "aiueo";

	private record Syllable(String hepburn, String kunrei) {
	}

	private static final Map<String, String> PARTICLES = Map.of("は", "wa", "へ", "e", "を", "o");

	private static final Map<String, Syllable> SYLLABLES = buildSyllables();

	private RomajiConverter() {
	}

	public static String toHepburn(String kana) {
		return convert(kana, true);
	}

	public static String toKunrei(String kana) {
		return convert(kana, false);
	}

	/** Dzieli zapis na znaki; yōon ({@code きゃ}) to jeden element, {@code っ} osobny. */
	public static List<String> split(String kana) {
		List<String> result = new ArrayList<>();
		int i = 0;
		while (i < kana.length()) {
			int length = i + 2 <= kana.length() && SYLLABLES.containsKey(kana.substring(i, i + 2)) ? 2 : 1;
			String token = kana.substring(i, i + length);
			if (!token.equals(SMALL_TSU) && !SYLLABLES.containsKey(token)) {
				throw new IllegalArgumentException("Nieobsługiwany znak '%s' w '%s'".formatted(token, kana));
			}
			result.add(token);
			i += length;
		}
		return result;
	}

	private static String convert(String text, boolean hepburn) {
		if (!text.contains(" ")) {
			return convertWord(text, hepburn);
		}
		return Arrays.stream(text.split(" "))
				.map(word -> PARTICLES.containsKey(word) ? PARTICLES.get(word) : convertWord(word, hepburn))
				.collect(Collectors.joining(" "));
	}

	private static String convertWord(String kana, boolean hepburn) {
		StringBuilder out = new StringBuilder();
		String previous = "";
		for (String token : split(kana)) {
			if (token.equals(SMALL_TSU)) {
				if (previous.equals(SMALL_TSU)) {
					throw new IllegalArgumentException("Podwójne っ w '%s'".formatted(kana));
				}
				previous = token;
				continue;
			}
			Syllable syllable = SYLLABLES.get(token);
			String romaji = hepburn ? syllable.hepburn() : syllable.kunrei();
			if (previous.equals(SMALL_TSU)) {
				if (VOWELS.indexOf(romaji.charAt(0)) >= 0) {
					throw new IllegalArgumentException("っ przed samogłoską w '%s'".formatted(kana));
				}
				out.append(romaji.startsWith("ch") ? 't' : romaji.charAt(0));
			}
			else if (previous.equals(N) && (VOWELS + "y").indexOf(romaji.charAt(0)) >= 0) {
				out.append('\'');
			}
			out.append(romaji);
			previous = token;
		}
		if (previous.equals(SMALL_TSU)) {
			throw new IllegalArgumentException("っ na końcu '%s'".formatted(kana));
		}
		return out.toString();
	}

	private static Map<String, Syllable> buildSyllables() {
		Map<String, Syllable> map = new HashMap<>();
		row(map, "あいうえお", "a i u e o", "a i u e o");
		row(map, "かきくけこ", "ka ki ku ke ko", "ka ki ku ke ko");
		row(map, "さしすせそ", "sa shi su se so", "sa si su se so");
		row(map, "たちつてと", "ta chi tsu te to", "ta ti tu te to");
		row(map, "なにぬねの", "na ni nu ne no", "na ni nu ne no");
		row(map, "はひふへほ", "ha hi fu he ho", "ha hi hu he ho");
		row(map, "まみむめも", "ma mi mu me mo", "ma mi mu me mo");
		row(map, "やゆよ", "ya yu yo", "ya yu yo");
		row(map, "らりるれろ", "ra ri ru re ro", "ra ri ru re ro");
		row(map, "わをん", "wa wo n", "wa o n");
		row(map, "がぎぐげご", "ga gi gu ge go", "ga gi gu ge go");
		row(map, "ざじずぜぞ", "za ji zu ze zo", "za zi zu ze zo");
		row(map, "だぢづでど", "da ji zu de do", "da zi zu de do");
		row(map, "ばびぶべぼ", "ba bi bu be bo", "ba bi bu be bo");
		row(map, "ぱぴぷぺぽ", "pa pi pu pe po", "pa pi pu pe po");
		yoon(map, "き", "ky", "ky");
		yoon(map, "し", "sh", "sy");
		yoon(map, "ち", "ch", "ty");
		yoon(map, "に", "ny", "ny");
		yoon(map, "ひ", "hy", "hy");
		yoon(map, "み", "my", "my");
		yoon(map, "り", "ry", "ry");
		yoon(map, "ぎ", "gy", "gy");
		yoon(map, "じ", "j", "zy");
		yoon(map, "び", "by", "by");
		yoon(map, "ぴ", "py", "py");
		return Map.copyOf(map);
	}

	private static void row(Map<String, Syllable> map, String glyphs, String hepburn, String kunrei) {
		String[] h = hepburn.split(" ");
		String[] k = kunrei.split(" ");
		for (int i = 0; i < h.length; i++) {
			map.put(glyphs.substring(i, i + 1), new Syllable(h[i], k[i]));
		}
	}

	private static void yoon(Map<String, Syllable> map, String base, String hepburn, String kunrei) {
		map.put(base + "ゃ", new Syllable(hepburn + "a", kunrei + "a"));
		map.put(base + "ゅ", new Syllable(hepburn + "u", kunrei + "u"));
		map.put(base + "ょ", new Syllable(hepburn + "o", kunrei + "o"));
	}

}
