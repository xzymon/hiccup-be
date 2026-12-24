package com.xzymon.hiccup.common;

public enum ExerciseType {

	ROMAJI_TO_KANA(ItemKind.KANA, false),
	KANA_TO_ROMAJI(ItemKind.KANA, false),
	PL_TO_WORD(ItemKind.WORD, false),
	WORD_TO_ROMAJI(ItemKind.WORD, false),
	WORD_TO_ROMAJI_TYPED(ItemKind.WORD, true),
	NAME_TO_ROMAJI_TYPED(ItemKind.CHARACTER, true);

	private final ItemKind itemKind;
	private final boolean typed;

	ExerciseType(ItemKind itemKind, boolean typed) {
		this.itemKind = itemKind;
		this.typed = typed;
	}

	/** Czego dotyczy pytanie: znaku, słowa czy postaci. */
	public ItemKind itemKind() {
		return itemKind;
	}

	public boolean isAboutKana() {
		return itemKind == ItemKind.KANA;
	}

	/** Czy odpowiedź się wpisuje (w przeciwnym razie wybiera z opcji). */
	public boolean isTyped() {
		return typed;
	}

	/** Czy pytanie może dotyczyć zwrotu z kilku słów. */
	public boolean allowsPhrases() {
		return this == WORD_TO_ROMAJI_TYPED;
	}

}
