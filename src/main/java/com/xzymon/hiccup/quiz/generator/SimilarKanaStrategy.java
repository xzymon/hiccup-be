package com.xzymon.hiccup.quiz.generator;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.xzymon.hiccup.catalog.CatalogService;
import com.xzymon.hiccup.common.ExerciseType;
import com.xzymon.hiccup.quiz.domain.AnswerOption;
import com.xzymon.hiccup.quiz.domain.DistractorKind;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Znaki podobne: ze słownika podobieństw i z historii własnych pomyłek. */
@Component
@Order(1)
@RequiredArgsConstructor
class SimilarKanaStrategy implements DistractorStrategy {

	private final CatalogService catalog;
	private final Shuffler shuffler;

	@Override
	public boolean supports(ExerciseType type) {
		return type.isAboutKana();
	}

	@Override
	public List<AnswerOption> candidates(int kanaId, DistractorContext context) {
		Map<Integer, Integer> scores = new HashMap<>();
		catalog.similarTo(kanaId).forEach(s -> scores.put(s.kanaId(), s.weight()));
		// każda pomyłka waży tyle, co jeden stopień podobieństwa
		context.confusions().getOrDefault(kanaId, Map.of())
				.forEach((other, count) -> scores.merge(other, count, Integer::sum));
		return shuffler.shuffled(scores.keySet()).stream()
				.sorted(Comparator.comparing(scores::get, Comparator.reverseOrder()))
				.map(id -> AnswerOption.kana(id, DistractorKind.SIMILAR))
				.toList();
	}

}
