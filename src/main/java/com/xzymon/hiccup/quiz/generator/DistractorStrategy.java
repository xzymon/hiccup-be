package com.xzymon.hiccup.quiz.generator;

import java.util.List;

import com.xzymon.hiccup.common.ExerciseType;
import com.xzymon.hiccup.quiz.domain.AnswerOption;

/** Jeden sposób dobierania błędnych opcji. */
interface DistractorStrategy {

	boolean supports(ExerciseType type);

	/** Propozycje od najlepszej; {@link OptionGenerator} odrzuca niejednoznaczne i powtórzone. */
	List<AnswerOption> candidates(int itemId, DistractorContext context);

}
