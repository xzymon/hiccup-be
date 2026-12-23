package com.xzymon.hiccup.progress;

import java.time.Instant;

import com.xzymon.hiccup.common.ExerciseType;

/** Postęp elementu w postaci używanej przy wyborze pytań. */
public record ItemProgress(ExerciseType exerciseType, int itemId, double accuracy, int leitnerBox,
		Instant nextDueAt) {
}
