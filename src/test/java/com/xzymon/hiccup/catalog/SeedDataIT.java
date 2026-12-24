package com.xzymon.hiccup.catalog;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.xzymon.hiccup.IntegrationTest;
import com.xzymon.hiccup.catalog.domain.KanaCategory;
import com.xzymon.hiccup.romaji.RomajiConverter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

/** Dane startowe zgodne z zasadami romaji i ze sobą nawzajem. */
class SeedDataIT extends IntegrationTest {

	@Autowired
	private CatalogService catalog;

	@Test
	void containsAllKana() {
		assertThat(catalog.kana().stream().collect(Collectors.groupingBy(KanaItem::category, Collectors.counting())))
				.isEqualTo(Map.of(KanaCategory.BASIC, 46L, KanaCategory.DAKUTEN, 20L, KanaCategory.HANDAKUTEN, 5L,
						KanaCategory.YOON, 33L));
	}

	@Test
	void kanaRomajiMatchesConverter() {
		assertThat(catalog.kana()).allSatisfy(k -> {
			assertThat(k.romaji()).isEqualTo(RomajiConverter.toHepburn(k.glyph()));
			assertThat(k.romajiKunrei()).isEqualTo(RomajiConverter.toKunrei(k.glyph()));
		});
	}

	@Test
	void wordRomajiMatchesConverter() {
		assertThat(catalog.words()).isNotEmpty().allSatisfy(w -> {
			assertThat(w.romaji()).isEqualTo(RomajiConverter.toHepburn(w.kana()));
			assertThat(w.romajiKunrei()).isEqualTo(RomajiConverter.toKunrei(w.kana()));
			assertThat(w.translations()).isNotEmpty();
			assertThat(w.topicIds()).isNotEmpty();
		});
	}

	@Test
	void particleOMayAlsoBeWrittenAsWo() {
		assertThat(catalog.words()).filteredOn(w -> w.kana().contains(" を ")).isNotEmpty()
				.allSatisfy(w -> assertThat(w.romajiAlt()).containsExactly(w.romaji().replace(" o ", " wo ")));
	}

	@Test
	void wordKanaMatchesSpelling() {
		assertThat(catalog.words()).allSatisfy(w -> {
			List<String> stored = jdbc.sql("""
					SELECT k.glyph FROM word_kana wk JOIN kana k ON k.id = wk.kana_id
					WHERE wk.word_id = :id ORDER BY wk.position
					""").param("id", w.id()).query(String.class).list();
			List<String> expected = RomajiConverter.split(w.kana().replace(" ", "")).stream()
					.filter(t -> !t.equals(RomajiConverter.SMALL_TSU)).toList();
			assertThat(stored).isEqualTo(expected);
		});
	}

	@Test
	void characterRomajiMatchesConverter() {
		assertThat(catalog.characters(null)).isNotEmpty().allSatisfy(c -> {
			assertThat(c.romaji()).isEqualToIgnoringCase(RomajiConverter.toHepburn(c.kana()));
			assertThat(c.romajiKunrei()).isEqualToIgnoringCase(RomajiConverter.toKunrei(c.kana()));
			assertThat(c.romaji()).matches("[A-Z][a-z']*( [A-Z][a-z']*)?");
			assertThat(c.kanaIds()).isNotEmpty();
		});
	}

	@Test
	void characterImagePathsAreSafeAndUnique() {
		assertThat(catalog.characters(null)).extracting(CharacterItem::imagePath)
				.doesNotHaveDuplicates()
				.allSatisfy(path -> assertThat(path).matches("[a-z0-9-]+/[a-z0-9]+(-[a-z0-9]+)*\\.png"))
				.contains("bleach/kurosaki-ichigo.png", "jujutsu-kaisen/zenin-maki.png");
	}

}
