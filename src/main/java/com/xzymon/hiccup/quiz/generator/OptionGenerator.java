package com.xzymon.hiccup.quiz.generator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.xzymon.hiccup.catalog.CatalogService;
import com.xzymon.hiccup.catalog.KanaItem;
import com.xzymon.hiccup.catalog.WordItem;
import com.xzymon.hiccup.common.ExerciseType;
import com.xzymon.hiccup.quiz.domain.AnswerOption;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Układa opcje pytania: poprawną i błędne, brane po kolei z każdej strategii. */
@Component
@RequiredArgsConstructor
public class OptionGenerator {

	private final CatalogService catalog;
	private final List<DistractorStrategy> strategies;
	private final Shuffler shuffler;

	/** @return opcje w losowej kolejności, dokładnie jedna poprawna; pusta lista, gdy odpowiedź się wpisuje */
	public List<AnswerOption> generate(ExerciseType type, int itemId, int optionCount, DistractorContext context) {
		if (type.isTyped()) {
			return List.of();
		}
		List<AnswerOption> options = new ArrayList<>();
		options.add(correctOption(type, itemId));
		List<Iterator<AnswerOption>> sources = new ArrayList<>(strategies.stream()
				.filter(s -> s.supports(type))
				.map(s -> s.candidates(itemId, context).iterator())
				.toList());
		Map<Integer, KanaItem> kana = catalog.kanaById();
		Map<Integer, WordItem> words = catalog.wordsById();
		while (options.size() < optionCount && !sources.isEmpty()) {
			Iterator<Iterator<AnswerOption>> round = sources.iterator();
			while (round.hasNext() && options.size() < optionCount) {
				Iterator<AnswerOption> source = round.next();
				AnswerOption next = null;
				while (next == null && source.hasNext()) {
					AnswerOption candidate = source.next();
					if (options.stream().noneMatch(o -> indistinguishable(o, candidate, kana, words))) {
						next = candidate;
					}
				}
				if (next == null) {
					round.remove();
				}
				else {
					options.add(next);
				}
			}
		}
		return shuffler.shuffled(options);
	}

	private AnswerOption correctOption(ExerciseType type, int itemId) {
		return switch (type) {
			case ROMAJI_TO_KANA, KANA_TO_ROMAJI -> AnswerOption.kana(itemId, null);
			case PL_TO_WORD -> AnswerOption.word(itemId, null);
			case WORD_TO_ROMAJI -> AnswerOption.text(catalog.wordsById().get(itemId).romaji(), null);
			case WORD_TO_ROMAJI_TYPED, NAME_TO_ROMAJI_TYPED -> throw new IllegalArgumentException("Ćwiczenie bez opcji: " + type);
		};
	}

	/**
	 * Dwie opcje nie mogą być naraz poprawne: znaki o tym samym romaji ({@code じ}/{@code ぢ}) i słowa
	 * o wspólnym tłumaczeniu się wykluczają.
	 */
	private static boolean indistinguishable(AnswerOption a, AnswerOption b, Map<Integer, KanaItem> kana,
			Map<Integer, WordItem> words) {
		if (a.kanaId() != null) {
			return kana.get(a.kanaId()).romaji().equals(kana.get(b.kanaId()).romaji());
		}
		if (a.wordId() != null) {
			return a.wordId().equals(b.wordId()) || !Collections.disjoint(
					words.get(a.wordId()).translations(), words.get(b.wordId()).translations());
		}
		return a.text().equals(b.text());
	}

}
