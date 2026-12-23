package com.xzymon.hiccup.quiz.domain;

/**
 * Opcja przed zapisaniem: dokładnie jedno z {@code kanaId}, {@code wordId}, {@code text} jest ustawione,
 * a {@code distractorKind} = null oznacza poprawną odpowiedź.
 */
public record AnswerOption(Integer kanaId, Integer wordId, String text, DistractorKind distractorKind) {

	public static AnswerOption kana(int kanaId, DistractorKind kind) {
		return new AnswerOption(kanaId, null, null, kind);
	}

	public static AnswerOption word(int wordId, DistractorKind kind) {
		return new AnswerOption(null, wordId, null, kind);
	}

	public static AnswerOption text(String text, DistractorKind kind) {
		return new AnswerOption(null, null, text, kind);
	}

	public boolean isCorrect() {
		return distractorKind == null;
	}

}
