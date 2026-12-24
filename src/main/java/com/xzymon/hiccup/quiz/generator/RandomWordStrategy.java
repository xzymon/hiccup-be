package com.xzymon.hiccup.quiz.generator;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import com.xzymon.hiccup.catalog.CatalogService;
import com.xzymon.hiccup.catalog.WordItem;
import com.xzymon.hiccup.common.ExerciseType;
import com.xzymon.hiccup.quiz.domain.AnswerOption;
import com.xzymon.hiccup.quiz.domain.DistractorKind;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Losowe słowa, najpierw mające wspólne znaki z pytanym. */
@Component
@Order(2)
@RequiredArgsConstructor
class RandomWordStrategy implements DistractorStrategy {

	private final CatalogService catalog;
	private final Shuffler shuffler;

	@Override
	public boolean supports(ExerciseType type) {
		return type == ExerciseType.PL_TO_WORD;
	}

	@Override
	public List<AnswerOption> candidates(int wordId, DistractorContext context) {
		WordItem target = catalog.wordsById().get(wordId);
		return shuffler.shuffled(catalog.singleWords()).stream()
				.sorted(Comparator.comparing((WordItem w) -> Collections.disjoint(w.kanaIds(), target.kanaIds())))
				.map(w -> AnswerOption.word(w.id(), DistractorKind.RANDOM))
				.toList();
	}

}
