package com.xzymon.hiccup.quiz.api;

import java.net.URI;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

import com.xzymon.hiccup.catalog.domain.KanaCategory;
import com.xzymon.hiccup.common.ExerciseType;
import com.xzymon.hiccup.common.HiccupProperties;
import com.xzymon.hiccup.generated.api.QuizApi;
import com.xzymon.hiccup.generated.model.AnswerRequestDto;
import com.xzymon.hiccup.generated.model.AnswerResultDto;
import com.xzymon.hiccup.generated.model.CreateSessionRequestDto;
import com.xzymon.hiccup.generated.model.SessionDto;
import com.xzymon.hiccup.generated.model.SessionPageDto;
import com.xzymon.hiccup.generated.model.SessionSummaryDto;
import com.xzymon.hiccup.quiz.QuizService;
import com.xzymon.hiccup.quiz.domain.SessionConfig;
import com.xzymon.hiccup.user.CurrentUserProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class SessionController implements QuizApi {

	private static final int DEFAULT_KANA_OPTIONS = 4;
	private static final int DEFAULT_WORD_OPTIONS = 3;

	private final QuizService quiz;
	private final CurrentUserProvider currentUser;
	private final HiccupProperties properties;

	@Override
	public ResponseEntity<SessionDto> createSession(CreateSessionRequestDto request) {
		List<ExerciseType> types = request.getExerciseTypes().stream()
				.map(t -> ExerciseType.valueOf(t.name())).distinct().toList();
		SessionConfig config = new SessionConfig(
				Objects.requireNonNullElse(request.getQuestionCount(), properties.quiz().defaultQuestionCount()),
				Objects.requireNonNullElse(request.getKanaOptionCount(), DEFAULT_KANA_OPTIONS),
				Objects.requireNonNullElse(request.getWordOptionCount(), DEFAULT_WORD_OPTIONS),
				orEmpty(request.getKanaCategories()).stream().map(c -> KanaCategory.valueOf(c.name())).toList(),
				List.copyOf(orEmpty(request.getTopicIds())),
				List.copyOf(orEmpty(request.getSeriesIds())),
				Boolean.TRUE.equals(request.getIncludeLockedWords()));
		SessionDto session = quiz.createSession(currentUser.currentUserId(), types, config);
		return ResponseEntity.created(URI.create("/api/sessions/" + session.getId())).body(session);
	}

	@Override
	public ResponseEntity<SessionPageDto> listSessions(Integer page, Integer size) {
		return ResponseEntity.ok(quiz.listSessions(currentUser.currentUserId(), page, size));
	}

	@Override
	public ResponseEntity<SessionDto> getSession(Long sessionId) {
		return ResponseEntity.ok(quiz.getSession(currentUser.currentUserId(), sessionId));
	}

	@Override
	public ResponseEntity<AnswerResultDto> answerQuestion(Long sessionId, Long questionId, AnswerRequestDto answer) {
		return ResponseEntity.ok(quiz.answer(currentUser.currentUserId(), sessionId, questionId,
				answer.getOptionId(), answer.getText(), answer.getResponseMs()));
	}

	@Override
	public ResponseEntity<SessionSummaryDto> finishSession(Long sessionId) {
		return ResponseEntity.ok(quiz.finish(currentUser.currentUserId(), sessionId));
	}

	@Override
	public ResponseEntity<SessionSummaryDto> getSessionSummary(Long sessionId) {
		return ResponseEntity.ok(quiz.summary(currentUser.currentUserId(), sessionId));
	}

	private static <T> Collection<T> orEmpty(Collection<T> items) {
		return items == null ? List.of() : items;
	}

}
