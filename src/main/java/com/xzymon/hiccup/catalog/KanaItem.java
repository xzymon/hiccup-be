package com.xzymon.hiccup.catalog;

import com.xzymon.hiccup.catalog.domain.KanaCategory;
import com.xzymon.hiccup.catalog.domain.Script;

/** Znak w postaci używanej poza katalogiem (encje nie wychodzą poza serwisy). */
public record KanaItem(int id, Script script, String glyph, String romaji, String romajiKunrei,
		KanaCategory category, String gojuonRow, String gojuonCol, int sortOrder) {
}
