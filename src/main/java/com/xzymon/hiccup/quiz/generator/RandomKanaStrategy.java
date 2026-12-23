package com.xzymon.hiccup.quiz.generator;

import java.util.Comparator;
import java.util.List;

import com.xzymon.hiccup.catalog.CatalogService;
import com.xzymon.hiccup.catalog.KanaItem;
import com.xzymon.hiccup.common.ExerciseType;
import com.xzymon.hiccup.quiz.domain.AnswerOption;
import com.xzymon.hiccup.quiz.domain.DistractorKind;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Losowe znaki: najpierw już ćwiczone, a gdy ich brakuje, sąsiednie w kolejności nauki. */
@Component
@Order(3)
@RequiredArgsConstructor
class RandomKanaStrategy implements DistractorStrategy {

	private static final int NEIGHBOURHOOD = 10;

	private final CatalogService catalog;
	private final Shuffler shuffler;

	@Override
	public boolean supports(ExerciseType type) {
		return type.isAboutKana();
	}

	@Override
	public List<AnswerOption> candidates(int kanaId, DistractorContext context) {
		KanaItem target = catalog.kanaById().get(kanaId);
		return shuffler.shuffled(catalog.kana(target.script())).stream()
				.sorted(Comparator.comparingInt((KanaItem k) -> context.practisedKanaIds().contains(k.id()) ? 0
						: 1 + Math.abs(k.sortOrder() - target.sortOrder()) / NEIGHBOURHOOD))
				.map(k -> AnswerOption.kana(k.id(), DistractorKind.RANDOM))
				.toList();
	}

}
