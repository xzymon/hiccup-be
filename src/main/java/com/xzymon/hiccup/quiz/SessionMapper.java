package com.xzymon.hiccup.quiz;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;

import com.xzymon.hiccup.catalog.CatalogService;
import com.xzymon.hiccup.catalog.CharacterItem;
import com.xzymon.hiccup.catalog.KanaItem;
import com.xzymon.hiccup.catalog.WordItem;
import com.xzymon.hiccup.common.ExerciseType;
import com.xzymon.hiccup.generated.model.AnswerModeDto;
import com.xzymon.hiccup.generated.model.AnswerResultDto;
import com.xzymon.hiccup.generated.model.ExerciseTypeDto;
import com.xzymon.hiccup.generated.model.FeedbackDto;
import com.xzymon.hiccup.generated.model.MistakeDto;
import com.xzymon.hiccup.generated.model.QuestionDto;
import com.xzymon.hiccup.generated.model.QuestionOptionDto;
import com.xzymon.hiccup.generated.model.SessionDto;
import com.xzymon.hiccup.generated.model.SessionListItemDto;
import com.xzymon.hiccup.generated.model.SessionSummaryDto;
import com.xzymon.hiccup.generated.model.TextKindDto;
import com.xzymon.hiccup.quiz.domain.Question;
import com.xzymon.hiccup.quiz.domain.QuestionOption;
import com.xzymon.hiccup.quiz.domain.QuizSession;
import com.xzymon.hiccup.quiz.repository.QuizSessionRepository.SessionCounts;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Encje quizu → DTO. Poprawna opcja trafia do DTO tylko w wyniku odpowiedzi. */
@Component
@RequiredArgsConstructor
class SessionMapper {

	private final CatalogService catalog;

	SessionDto toDto(QuizSession session) {
		return new SessionDto()
				.id(session.getId())
				.exerciseTypes(types(session))
				.startedAt(utc(session.getStartedAt()))
				.finishedAt(utc(session.getFinishedAt()))
				.questions(session.getQuestions().stream().map(this::toDto).toList());
	}

	SessionListItemDto toListItem(QuizSession session, SessionCounts counts) {
		return new SessionListItemDto()
				.id(session.getId())
				.exerciseTypes(types(session))
				.startedAt(utc(session.getStartedAt()))
				.finishedAt(utc(session.getFinishedAt()))
				.questionCount((int) counts.questions())
				.answeredCount((int) counts.answered())
				.correctCount((int) counts.correct());
	}

	AnswerResultDto toResult(Question question) {
		return new AnswerResultDto()
				.correct(question.getCorrect())
				.chosenOptionId(question.getChosenOptionId())
				.correctOptionId(question.getExerciseType().isTyped() ? null : question.getCorrectOption().getId())
				.answerText(question.getAnswerText())
				.feedback(feedback(question));
	}

	SessionSummaryDto toSummary(QuizSession session) {
		List<Question> answered = session.getQuestions().stream().filter(Question::isAnswered).toList();
		int correct = (int) answered.stream().filter(Question::getCorrect).count();
		SessionSummaryDto summary = new SessionSummaryDto()
				.sessionId(session.getId())
				.startedAt(utc(session.getStartedAt()))
				.finishedAt(utc(session.getFinishedAt()))
				.questionCount(session.getQuestions().size())
				.answeredCount(answered.size())
				.correctCount(correct)
				.mistakes(answered.stream().filter(q -> !q.getCorrect()).map(this::toMistake).toList());
		if (!answered.isEmpty()) {
			summary.accuracy((double) correct / answered.size());
			summary.avgResponseMs((int) Math.round(
					answered.stream().mapToInt(Question::getResponseMs).average().orElseThrow()));
		}
		return summary;
	}

	private QuestionDto toDto(Question question) {
		return new QuestionDto()
				.id(question.getId())
				.ordinal(question.getOrdinal())
				.exerciseType(ExerciseTypeDto.valueOf(question.getExerciseType().name()))
				.answerMode(question.getExerciseType().isTyped() ? AnswerModeDto.TEXT : AnswerModeDto.CHOICE)
				.prompt(prompt(question))
				.promptKind(promptKind(question.getExerciseType()))
				.optionKind(optionKind(question.getExerciseType()))
				.options(question.getOptions().stream()
						.map(o -> new QuestionOptionDto().id(o.getId()).label(label(question, o)))
						.toList())
				.result(question.isAnswered() ? toResult(question) : null);
	}

	private MistakeDto toMistake(Question question) {
		boolean typed = question.getExerciseType().isTyped();
		String chosenLabel = typed ? question.getAnswerText() : question.getOptions().stream()
				.filter(o -> Objects.equals(o.getId(), question.getChosenOptionId()))
				.findFirst()
				.map(o -> label(question, o))
				.orElse(null);
		return new MistakeDto()
				.questionId(question.getId())
				.exerciseType(ExerciseTypeDto.valueOf(question.getExerciseType().name()))
				.prompt(prompt(question))
				.chosenLabel(chosenLabel)
				.correctLabel(typed ? feedback(question).getRomaji()
						: label(question, question.getCorrectOption()))
				.feedback(feedback(question));
	}

	private String prompt(Question question) {
		return switch (question.getExerciseType()) {
			case ROMAJI_TO_KANA -> kana(question.getKanaId()).romaji();
			case KANA_TO_ROMAJI -> kana(question.getKanaId()).glyph();
			case PL_TO_WORD -> word(question.getWordId()).primaryTranslation();
			case WORD_TO_ROMAJI, WORD_TO_ROMAJI_TYPED -> word(question.getWordId()).kana();
			case NAME_TO_ROMAJI_TYPED -> character(question.getCharacterId()).kana();
		};
	}

	private String label(Question question, QuestionOption option) {
		return switch (question.getExerciseType()) {
			case ROMAJI_TO_KANA -> kana(option.getOptionKanaId()).glyph();
			case KANA_TO_ROMAJI -> kana(option.getOptionKanaId()).romaji();
			case PL_TO_WORD -> word(option.getOptionWordId()).kana();
			case WORD_TO_ROMAJI -> option.getOptionText();
			case WORD_TO_ROMAJI_TYPED, NAME_TO_ROMAJI_TYPED -> throw new IllegalArgumentException("Pytanie bez opcji");
		};
	}

	private static TextKindDto promptKind(ExerciseType type) {
		return switch (type) {
			case ROMAJI_TO_KANA -> TextKindDto.ROMAJI;
			case KANA_TO_ROMAJI, WORD_TO_ROMAJI, WORD_TO_ROMAJI_TYPED, NAME_TO_ROMAJI_TYPED -> TextKindDto.KANA;
			case PL_TO_WORD -> TextKindDto.POLISH;
		};
	}

	private static TextKindDto optionKind(ExerciseType type) {
		return switch (type) {
			case ROMAJI_TO_KANA, PL_TO_WORD -> TextKindDto.KANA;
			case KANA_TO_ROMAJI, WORD_TO_ROMAJI, WORD_TO_ROMAJI_TYPED, NAME_TO_ROMAJI_TYPED -> TextKindDto.ROMAJI;
		};
	}

	/** Kunrei tylko wtedy, gdy różni się od Hepburna; tłumaczenia tylko dla słówek, seria i obrazek tylko dla postaci. */
	private FeedbackDto feedback(Question question) {
		return switch (question.getExerciseType().itemKind()) {
			case KANA -> {
				KanaItem kana = kana(question.getKanaId());
				yield feedback(kana.glyph(), kana.romaji(), kana.romajiKunrei());
			}
			case WORD -> {
				WordItem word = word(question.getWordId());
				yield feedback(word.kana(), word.romaji(), word.romajiKunrei()).translations(word.translations());
			}
			case CHARACTER -> {
				CharacterItem character = character(question.getCharacterId());
				yield feedback(character.kana(), character.romaji(), character.romajiKunrei())
						.series(character.series().name())
						.imagePath(character.imagePath());
			}
		};
	}

	private static FeedbackDto feedback(String kana, String romaji, String kunrei) {
		return new FeedbackDto().kana(kana).romaji(romaji).romajiKunrei(kunrei.equals(romaji) ? null : kunrei);
	}

	private KanaItem kana(int id) {
		return catalog.kanaById().get(id);
	}

	private WordItem word(int id) {
		return catalog.wordsById().get(id);
	}

	private CharacterItem character(int id) {
		return catalog.charactersById().get(id);
	}

	private static List<ExerciseTypeDto> types(QuizSession session) {
		return session.getExerciseTypes().stream().map(t -> ExerciseTypeDto.valueOf(t.name())).toList();
	}

	private static OffsetDateTime utc(Instant instant) {
		return instant == null ? null : instant.atOffset(ZoneOffset.UTC);
	}

}
