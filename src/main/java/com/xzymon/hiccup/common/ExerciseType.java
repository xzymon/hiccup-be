package com.xzymon.hiccup.common;

public enum ExerciseType {

	ROMAJI_TO_KANA(true),
	KANA_TO_ROMAJI(true),
	PL_TO_WORD(false),
	WORD_TO_ROMAJI(false);

	private final boolean aboutKana;

	ExerciseType(boolean aboutKana) {
		this.aboutKana = aboutKana;
	}

	/** Czy elementem nauki jest znak (w przeciwnym razie słowo). */
	public boolean isAboutKana() {
		return aboutKana;
	}

}
