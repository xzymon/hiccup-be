package com.xzymon.hiccup.quiz;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.xzymon.hiccup.catalog.CatalogService;
import com.xzymon.hiccup.catalog.KanaItem;
import com.xzymon.hiccup.catalog.WordItem;
import com.xzymon.hiccup.catalog.domain.Script;
import com.xzymon.hiccup.common.ApiException;
import com.xzymon.hiccup.common.ExerciseType;
import com.xzymon.hiccup.generated.model.AnswerResultDto;
import com.xzymon.hiccup.generated.model.SessionDto;
import com.xzymon.hiccup.generated.model.SessionPageDto;
import com.xzymon.hiccup.generated.model.SessionSummaryDto;
import com.xzymon.hiccup.progress.ItemProgress;
import com.xzymon.hiccup.progress.ProgressService;
import com.xzymon.hiccup.quiz.domain.Question;
import com.xzymon.hiccup.quiz.domain.QuestionOption;
import com.xzymon.hiccup.quiz.domain.QuizSession;
import com.xzymon.hiccup.quiz.domain.SessionConfig;
import com.xzymon.hiccup.quiz.generator.DistractorContext;
import com.xzymon.hiccup.quiz.generator.ItemSelector;
import com.xzymon.hiccup.quiz.generator.OptionGenerator;
import com.xzymon.hiccup.quiz.generator.Shuffler;
import com.xzymon.hiccup.quiz.repository.QuizSessionRepository;
import com.xzymon.hiccup.quiz.repository.QuizSessionRepository.SessionCounts;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QuizService {

	private final QuizSessionRepository sessions;
	private final CatalogService catalog;
	private final ProgressService progress;
	private final ItemSelector itemSelector;
	private final OptionGenerator optionGenerator;
	private final Shuffler shuffler;
	private final SessionMapper mapper;
	private final Clock clock;

	/** Wybiera elementy i zapisuje od razu wszystkie pytania sesji wraz z opcjami. */
	@Transactional
	public SessionDto createSession(int userId, List<ExerciseType> types, SessionConfig config) {
		Instant now = now();
		List<ItemProgress> practised = progress.practisedItems(userId);
		List<ItemSelector.Item> items = itemSelector.select(candidates(userId, types, config), practised,
				config.questionCount(), now);
		if (items.isEmpty()) {
			throw ApiException.unprocessable("Brak elementów do ćwiczenia dla wybranych ustawień.");
		}
		DistractorContext context = new DistractorContext(
				practised.stream().filter(p -> p.exerciseType().isAboutKana()).map(ItemProgress::itemId)
						.collect(Collectors.toUnmodifiableSet()),
				progress.kanaConfusions(userId));
		QuizSession session = new QuizSession(userId, types, config, now);
		for (ItemSelector.Item item : shuffler.shuffled(items)) {
			int optionCount = item.exerciseType().isAboutKana() ? config.kanaOptionCount() : config.wordOptionCount();
			Question question = session.addQuestion(item.exerciseType(), item.itemId());
			optionGenerator.generate(item.exerciseType(), item.itemId(), optionCount, context)
					.forEach(question::addOption);
		}
		return mapper.toDto(sessions.save(session));
	}

	public SessionDto getSession(int userId, long sessionId) {
		return mapper.toDto(sessions.findByIdAndUserId(sessionId, userId).orElseThrow(() -> noSession(sessionId)));
	}

	public SessionPageDto listSessions(int userId, int page, int size) {
		Page<QuizSession> found = sessions.findByUserId(userId,
				PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "startedAt", "id")));
		Map<Long, SessionCounts> counts = sessions
				.countQuestions(found.getContent().stream().map(QuizSession::getId).toList()).stream()
				.collect(Collectors.toMap(SessionCounts::sessionId, Function.identity()));
		return new SessionPageDto()
				.items(found.getContent().stream().map(s -> mapper.toListItem(s, counts.get(s.getId()))).toList())
				.page(page)
				.size(size)
				.totalItems(found.getTotalElements());
	}

	/** {@code optionId} = null oznacza pominięcie pytania (liczone jako błąd). */
	@Transactional
	public AnswerResultDto answer(int userId, long sessionId, long questionId, Long optionId, int responseMs) {
		QuizSession session = lock(userId, sessionId);
		Question question = session.getQuestions().stream()
				.filter(q -> q.getId() == questionId)
				.findFirst()
				.orElseThrow(() -> ApiException.notFound("Nie ma pytania %d w sesji %d.".formatted(questionId, sessionId)));
		if (session.isFinished()) {
			throw ApiException.conflict("Sesja jest już zakończona.");
		}
		if (question.isAnswered()) {
			throw ApiException.conflict("Na to pytanie już odpowiedziano.");
		}
		QuestionOption chosen = optionId == null ? null : question.getOptions().stream()
				.filter(o -> o.getId().equals(optionId))
				.findFirst()
				.orElseThrow(() -> ApiException.badRequest("Opcja %d nie należy do tego pytania.".formatted(optionId)));
		Instant now = now();
		question.answer(chosen, responseMs, now);
		progress.record(userId, question.getExerciseType(), question.getItemId(), question.getCorrect(), responseMs, now);
		return mapper.toResult(question);
	}

	@Transactional
	public SessionSummaryDto finish(int userId, long sessionId) {
		QuizSession session = lock(userId, sessionId);
		session.finish(now());
		return mapper.toSummary(session);
	}

	public SessionSummaryDto summary(int userId, long sessionId) {
		return mapper.toSummary(
				sessions.findByIdAndUserId(sessionId, userId).orElseThrow(() -> noSession(sessionId)));
	}

	private Map<ExerciseType, List<Integer>> candidates(int userId, List<ExerciseType> types, SessionConfig config) {
		Map<ExerciseType, List<Integer>> result = new EnumMap<>(ExerciseType.class);
		for (ExerciseType type : types) {
			result.put(type, type.isAboutKana() ? kanaIds(config) : wordIds(userId, config));
		}
		return result;
	}

	private List<Integer> kanaIds(SessionConfig config) {
		return catalog.kana(Script.HIRAGANA).stream()
				.filter(k -> config.kanaCategories().isEmpty() || config.kanaCategories().contains(k.category()))
				.map(KanaItem::id)
				.toList();
	}

	private List<Integer> wordIds(int userId, SessionConfig config) {
		Set<Integer> learnedKana = progress.learnedKanaIds(userId);
		return catalog.words().stream()
				.filter(w -> config.topicIds().isEmpty() || w.topicIds().stream().anyMatch(config.topicIds()::contains))
				.filter(w -> config.includeLockedWords() || learnedKana.containsAll(w.kanaIds()))
				.map(WordItem::id)
				.toList();
	}

	private QuizSession lock(int userId, long sessionId) {
		return sessions.findForUpdate(sessionId, userId).orElseThrow(() -> noSession(sessionId));
	}

	private static ApiException noSession(long sessionId) {
		return ApiException.notFound("Nie ma sesji %d.".formatted(sessionId));
	}

	/** Z dokładnością PostgreSQL, żeby odpowiedź API zgadzała się z późniejszym odczytem. */
	private Instant now() {
		return clock.instant().truncatedTo(ChronoUnit.MICROS);
	}

}
