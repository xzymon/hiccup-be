package com.xzymon.hiccup.quiz.generator;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.xzymon.hiccup.common.ExerciseType;
import com.xzymon.hiccup.common.HiccupProperties;
import com.xzymon.hiccup.progress.ItemProgress;
import com.xzymon.hiccup.quiz.generator.ItemSelector.Item;
import org.junit.jupiter.api.Test;

import static com.xzymon.hiccup.common.ExerciseType.KANA_TO_ROMAJI;
import static com.xzymon.hiccup.common.ExerciseType.ROMAJI_TO_KANA;
import static org.assertj.core.api.Assertions.assertThat;

class ItemSelectorTest {

	private static final Instant NOW = Instant.parse("2026-01-10T12:00:00Z");

	private final ItemSelector selector = new ItemSelector(new HiccupProperties(new HiccupProperties.User("me"),
			new HiccupProperties.Quiz(20, Collections.nCopies(6, Duration.ZERO), 2, 0.7)));

	private static ItemProgress progress(ExerciseType type, int id, double accuracy, int dueInDays) {
		return new ItemProgress(type, id, accuracy, 1, NOW.plus(Duration.ofDays(dueInDays)));
	}

	@Test
	void prefersDueThenWeakThenNew() {
		List<ItemProgress> practised = List.of(
				progress(KANA_TO_ROMAJI, 1, 1.0, 5), // umiem, jeszcze nie pora
				progress(KANA_TO_ROMAJI, 2, 0.5, 5),
				progress(KANA_TO_ROMAJI, 3, 0.2, 5),
				progress(KANA_TO_ROMAJI, 4, 1.0, -1),
				progress(KANA_TO_ROMAJI, 5, 1.0, -3));
		List<Item> items = selector.select(Map.of(KANA_TO_ROMAJI, List.of(1, 2, 3, 4, 5, 6, 7)), practised, 20, NOW);
		assertThat(items).extracting(Item::itemId).containsExactly(5, 4, 3, 2, 6, 7);
	}

	@Test
	void interleavesExerciseTypesAndRespectsLimit() {
		Map<ExerciseType, List<Integer>> candidates = new EnumMap<>(ExerciseType.class);
		candidates.put(ROMAJI_TO_KANA, List.of(1, 2, 3));
		candidates.put(KANA_TO_ROMAJI, List.of(1, 2, 3));
		assertThat(selector.select(candidates, List.of(), 3, NOW)).containsExactly(
				new Item(ROMAJI_TO_KANA, 1), new Item(KANA_TO_ROMAJI, 1), new Item(ROMAJI_TO_KANA, 2));
	}

}
