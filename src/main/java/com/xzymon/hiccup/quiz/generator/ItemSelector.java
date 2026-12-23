package com.xzymon.hiccup.quiz.generator;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.xzymon.hiccup.common.ExerciseType;
import com.xzymon.hiccup.common.HiccupProperties;
import com.xzymon.hiccup.progress.ItemProgress;
import org.springframework.stereotype.Component;

/**
 * Wybiera elementy do sesji: zaległe powtórki → elementy o niskiej skuteczności → nowe.
 * W obrębie każdej grupy typy ćwiczeń się przeplatają, żeby żaden nie wypchnął pozostałych.
 */
@Component
public class ItemSelector {

	public record Item(ExerciseType exerciseType, int itemId) {
	}

	private final double weakAccuracy;

	public ItemSelector(HiccupProperties properties) {
		this.weakAccuracy = properties.quiz().weakAccuracy();
	}

	/**
	 * @param candidates dozwolone elementy dla każdego typu ćwiczenia, w kolejności nauki
	 * @param practised  postęp elementów już ćwiczonych
	 */
	public List<Item> select(Map<ExerciseType, List<Integer>> candidates, Collection<ItemProgress> practised,
			int count, Instant now) {
		Map<Item, ItemProgress> progress = practised.stream()
				.collect(Collectors.toMap(p -> new Item(p.exerciseType(), p.itemId()), Function.identity()));
		List<List<Item>> due = new ArrayList<>();
		List<List<Item>> weak = new ArrayList<>();
		List<List<Item>> fresh = new ArrayList<>();
		candidates.forEach((type, ids) -> {
			List<Item> items = ids.stream().map(id -> new Item(type, id)).toList();
			List<ItemProgress> seen = items.stream().filter(progress::containsKey).map(progress::get).toList();
			due.add(seen.stream().filter(p -> isDue(p, now))
					.sorted(Comparator.comparing(ItemProgress::nextDueAt)).map(ItemSelector::toItem).toList());
			weak.add(seen.stream().filter(p -> !isDue(p, now) && p.accuracy() < weakAccuracy)
					.sorted(Comparator.comparingDouble(ItemProgress::accuracy)).map(ItemSelector::toItem).toList());
			fresh.add(items.stream().filter(i -> !progress.containsKey(i)).toList());
		});
		List<Item> result = new ArrayList<>();
		result.addAll(interleave(due));
		result.addAll(interleave(weak));
		result.addAll(interleave(fresh));
		return List.copyOf(result.subList(0, Math.min(count, result.size())));
	}

	private static boolean isDue(ItemProgress progress, Instant now) {
		return !progress.nextDueAt().isAfter(now);
	}

	private static Item toItem(ItemProgress progress) {
		return new Item(progress.exerciseType(), progress.itemId());
	}

	private static List<Item> interleave(List<List<Item>> lists) {
		List<Item> result = new ArrayList<>();
		int longest = lists.stream().mapToInt(List::size).max().orElse(0);
		for (int i = 0; i < longest; i++) {
			for (List<Item> list : lists) {
				if (i < list.size()) {
					result.add(list.get(i));
				}
			}
		}
		return result;
	}

}
