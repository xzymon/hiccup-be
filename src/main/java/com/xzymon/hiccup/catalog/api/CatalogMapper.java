package com.xzymon.hiccup.catalog.api;

import com.xzymon.hiccup.catalog.CharacterItem;
import com.xzymon.hiccup.catalog.KanaItem;
import com.xzymon.hiccup.catalog.WordItem;
import com.xzymon.hiccup.generated.model.CharacterDto;
import com.xzymon.hiccup.generated.model.KanaCategoryDto;
import com.xzymon.hiccup.generated.model.KanaDto;
import com.xzymon.hiccup.generated.model.ScriptDto;
import com.xzymon.hiccup.generated.model.WordDto;

public final class CatalogMapper {

	private CatalogMapper() {
	}

	public static KanaDto toDto(KanaItem kana) {
		return new KanaDto()
				.id(kana.id())
				.script(ScriptDto.valueOf(kana.script().name()))
				.glyph(kana.glyph())
				.romaji(kana.romaji())
				.romajiKunrei(kana.romajiKunrei())
				.category(KanaCategoryDto.valueOf(kana.category().name()))
				.gojuonRow(kana.gojuonRow())
				.gojuonCol(kana.gojuonCol())
				.sortOrder(kana.sortOrder());
	}

	public static WordDto toDto(WordItem word) {
		return new WordDto()
				.id(word.id())
				.kana(word.kana())
				.romaji(word.romaji())
				.romajiKunrei(word.romajiKunrei())
				.translations(word.translations())
				.topicIds(word.topicIds())
				.difficulty(word.difficulty())
				.notes(word.notes())
				.phrase(word.phrase());
	}

	public static CharacterDto toDto(CharacterItem character) {
		return new CharacterDto()
				.id(character.id())
				.seriesId(character.series().id())
				.familyKana(character.familyKana())
				.givenKana(character.givenKana())
				.kana(character.kana())
				.romaji(character.romaji())
				.romajiKunrei(character.romajiKunrei())
				.imagePath(character.imagePath());
	}

}
