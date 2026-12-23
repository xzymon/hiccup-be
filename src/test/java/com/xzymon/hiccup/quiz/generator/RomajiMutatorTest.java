package com.xzymon.hiccup.quiz.generator;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RomajiMutatorTest {

	private static List<String> mutate(String kana, Map<String, List<String>> replacements) {
		return RomajiMutator.mutations(kana, glyph -> replacements.getOrDefault(glyph, List.of()));
	}

	@Test
	void replacesWithSimilarKana() {
		assertThat(mutate("ねこ", Map.of("ね", List.of("れ"), "こ", List.of("ご")))).contains("reko", "nego");
	}

	@Test
	void changesVowelLength() {
		assertThat(mutate("がっこう", Map.of())).contains("gakko").doesNotContain("gakkouu");
		assertThat(mutate("おかあさん", Map.of())).contains("okasan");
		assertThat(mutate("ねこ", Map.of())).contains("nekou");
	}

	@Test
	void dropsAndAddsSmallTsu() {
		assertThat(mutate("きって", Map.of())).contains("kite");
		assertThat(mutate("ねこ", Map.of())).contains("nekko");
	}

	@Test
	void neverReturnsCorrectSpellingOrImpossibleOne() {
		// じ i ぢ czyta się tak samo; っ przed samogłoską nie istnieje
		assertThat(mutate("じ", Map.of("じ", List.of("ぢ")))).doesNotContain("ji");
		assertThat(mutate("きって", Map.of("て", List.of("う", "ん")))).containsExactly("kite");
	}

}
