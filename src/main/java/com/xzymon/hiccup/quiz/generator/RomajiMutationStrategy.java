package com.xzymon.hiccup.quiz.generator;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.xzymon.hiccup.catalog.CatalogService;
import com.xzymon.hiccup.catalog.KanaItem;
import com.xzymon.hiccup.catalog.SimilarKana;
import com.xzymon.hiccup.catalog.domain.Script;
import com.xzymon.hiccup.common.ExerciseType;
import com.xzymon.hiccup.quiz.domain.AnswerOption;
import com.xzymon.hiccup.quiz.domain.DistractorKind;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Wygenerowane błędne zapisy romaji; gdy jest ich za mało, zamiana znaku na inny z tego samego rzędu. */
@Component
@RequiredArgsConstructor
class RomajiMutationStrategy implements DistractorStrategy {

	private final CatalogService catalog;
	private final Shuffler shuffler;

	@Override
	public boolean supports(ExerciseType type) {
		return type == ExerciseType.WORD_TO_ROMAJI;
	}

	@Override
	public List<AnswerOption> candidates(int wordId, DistractorContext context) {
		String word = catalog.wordsById().get(wordId).kana();
		Map<Integer, KanaItem> byId = catalog.kanaById();
		Map<String, KanaItem> byGlyph = catalog.kana(Script.HIRAGANA).stream()
				.collect(Collectors.toMap(KanaItem::glyph, Function.identity()));
		List<String> similar = RomajiMutator.mutations(word,
				glyph -> catalog.similarTo(byGlyph.get(glyph).id()).stream()
						.map(SimilarKana::kanaId).map(id -> byId.get(id).glyph()).toList());
		List<String> sameRow = RomajiMutator.mutations(word,
				glyph -> byGlyph.values().stream()
						.filter(k -> k.gojuonRow().equals(byGlyph.get(glyph).gojuonRow()))
						.map(KanaItem::glyph).toList());
		return Stream.concat(shuffler.shuffled(similar).stream(), shuffler.shuffled(sameRow).stream())
				.map(text -> AnswerOption.text(text, DistractorKind.GENERATED))
				.toList();
	}

}
