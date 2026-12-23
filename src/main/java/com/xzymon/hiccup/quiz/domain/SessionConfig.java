package com.xzymon.hiccup.quiz.domain;

import java.util.List;

import com.xzymon.hiccup.catalog.domain.KanaCategory;

/** Ustawienia, z jakimi rozpoczęto sesję (kolumna {@code config}); puste listy = bez ograniczeń. */
public record SessionConfig(int questionCount, int kanaOptionCount, int wordOptionCount,
		List<KanaCategory> kanaCategories, List<Integer> topicIds, boolean includeLockedWords) {
}
