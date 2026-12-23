package com.xzymon.hiccup.quiz.generator;

import java.util.List;
import java.util.stream.Stream;

import com.xzymon.hiccup.catalog.CatalogService;
import com.xzymon.hiccup.catalog.KanaItem;
import com.xzymon.hiccup.common.ExerciseType;
import com.xzymon.hiccup.quiz.domain.AnswerOption;
import com.xzymon.hiccup.quiz.domain.DistractorKind;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Ten sam rząd tabeli gojūon ({@code ka} → {@code ki}), a potem ta sama samogłoska. */
@Component
@Order(2)
@RequiredArgsConstructor
class SameRowStrategy implements DistractorStrategy {

	private final CatalogService catalog;
	private final Shuffler shuffler;

	@Override
	public boolean supports(ExerciseType type) {
		return type.isAboutKana();
	}

	@Override
	public List<AnswerOption> candidates(int kanaId, DistractorContext context) {
		KanaItem target = catalog.kanaById().get(kanaId);
		List<KanaItem> sameScript = shuffler.shuffled(catalog.kana(target.script()));
		Stream<KanaItem> sameRow = sameScript.stream().filter(k -> k.gojuonRow().equals(target.gojuonRow()));
		Stream<KanaItem> sameVowel = sameScript.stream()
				.filter(k -> k.category() == target.category())
				.filter(k -> k.gojuonCol() != null && k.gojuonCol().equals(target.gojuonCol()));
		return Stream.concat(sameRow, sameVowel)
				.map(k -> AnswerOption.kana(k.id(), DistractorKind.SAME_ROW))
				.toList();
	}

}
