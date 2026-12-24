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

/** Słowa z tego samego tematu, najpierw o zbliżonej długości. */
@Component
@Order(1)
@RequiredArgsConstructor
class SameTopicWordStrategy implements DistractorStrategy {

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
				.filter(w -> !Collections.disjoint(w.topicIds(), target.topicIds()))
				.sorted(Comparator.comparingInt(w -> Math.abs(w.kana().length() - target.kana().length())))
				.map(w -> AnswerOption.word(w.id(), DistractorKind.SIMILAR))
				.toList();
	}

}
