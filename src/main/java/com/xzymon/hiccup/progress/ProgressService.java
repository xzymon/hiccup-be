package com.xzymon.hiccup.progress;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.xzymon.hiccup.catalog.CatalogService;
import com.xzymon.hiccup.catalog.KanaItem;
import com.xzymon.hiccup.catalog.WordItem;
import com.xzymon.hiccup.catalog.domain.Script;
import com.xzymon.hiccup.common.ExerciseType;
import com.xzymon.hiccup.common.HiccupProperties;
import com.xzymon.hiccup.progress.domain.UserProgress;
import com.xzymon.hiccup.progress.repository.AnswerStatsRepository;
import com.xzymon.hiccup.progress.repository.AnswerStatsRepository.AnswerTotals;
import com.xzymon.hiccup.progress.repository.AnswerStatsRepository.ConfusionRow;
import com.xzymon.hiccup.progress.repository.UserProgressRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProgressService {

	public enum Mastery {
		NEW, LEARNING, LEARNED
	}

	public record Stats(ExerciseType exerciseType, int attempts, int correct, double accuracy, int currentStreak,
			int leitnerBox, Integer avgResponseMs, Instant lastSeenAt, Instant nextDueAt) {
	}

	public record KanaState(KanaItem kana, Mastery mastery, List<Stats> stats) {
	}

	public record WordState(WordItem word, Mastery mastery, boolean unlocked, List<Stats> stats) {
	}

	public record ConfusionView(ExerciseType exerciseType, String prompt, String expected, String chosen, int count,
			Instant lastAt) {
	}

	/** {@code accuracyLast7Days} = null, gdy w ostatnich 7 dniach nie było odpowiedzi. */
	public record Summary(int kanaTotal, int kanaLearned, int kanaLearning, int wordsTotal, int wordsUnlocked,
			int wordsLearned, int dueNow, long answersTotal, Double accuracyLast7Days, int currentStreakDays) {
	}

	private final UserProgressRepository progressRepository;
	private final AnswerStatsRepository answerStats;
	private final CatalogService catalog;
	private final LeitnerScheduler scheduler;
	private final HiccupProperties properties;
	private final Clock clock;

	/** Uwzględnia odpowiedź w postępie; {@code itemId} to id znaku albo słowa. */
	@Transactional
	public void record(int userId, ExerciseType type, int itemId, boolean correct, int responseMs, Instant now) {
		Integer kanaId = type.isAboutKana() ? itemId : null;
		Integer wordId = type.isAboutKana() ? null : itemId;
		progressRepository.insertIfAbsent(userId, type.name(), kanaId, wordId);
		UserProgress progress = (type.isAboutKana()
				? progressRepository.findByUserIdAndExerciseTypeAndKanaId(userId, type, kanaId)
				: progressRepository.findByUserIdAndExerciseTypeAndWordId(userId, type, wordId)).orElseThrow();
		int box = scheduler.nextBox(progress.getLeitnerBox(), correct);
		progress.recordAnswer(correct, responseMs, box, now, scheduler.nextDueAt(box, now));
	}

	/** Postęp wszystkich ćwiczonych już elementów. */
	public List<ItemProgress> practisedItems(int userId) {
		return practised(userId).stream()
				.map(p -> new ItemProgress(p.getExerciseType(), p.getItemId(), p.getAccuracy(), p.getLeitnerBox(),
						p.getNextDueAt()))
				.toList();
	}

	/** Znaki, które użytkownik umie już odczytać; od nich zależy odblokowanie słów. */
	public Set<Integer> learnedKanaIds(int userId) {
		return learnedKanaIds(practised(userId));
	}

	public Map<Integer, Map<Integer, Integer>> kanaConfusions(int userId) {
		return answerStats.findKanaConfusions(userId);
	}

	public List<KanaState> kanaProgress(int userId, Script script) {
		List<UserProgress> practised = practised(userId);
		return kanaStates(practised, catalog.kana(script));
	}

	public List<WordState> wordProgress(int userId, Integer topicId) {
		return wordStates(practised(userId), catalog.words(topicId));
	}

	public Summary summary(int userId) {
		Instant now = clock.instant();
		List<UserProgress> practised = practised(userId);
		List<KanaState> kana = kanaStates(practised, catalog.kana());
		List<WordState> words = wordStates(practised, catalog.words());
		AnswerTotals answers = answerStats.countAnswers(userId, now.minus(Duration.ofDays(7)));
		return new Summary(
				kana.size(),
				(int) kana.stream().filter(k -> k.mastery() == Mastery.LEARNED).count(),
				(int) kana.stream().filter(k -> k.mastery() == Mastery.LEARNING).count(),
				words.size(),
				(int) words.stream().filter(WordState::unlocked).count(),
				(int) words.stream().filter(w -> w.mastery() == Mastery.LEARNED).count(),
				(int) practised.stream().filter(p -> !p.getNextDueAt().isAfter(now)).count(),
				answers.total(),
				answers.recent() == 0 ? null : (double) answers.recentCorrect() / answers.recent(),
				streakDays(answerStats.findSessionDays(userId, clock.getZone()), LocalDate.now(clock)));
	}

	public List<ConfusionView> confusions(int userId, List<ExerciseType> types, Instant since, int limit) {
		List<ExerciseType> effectiveTypes = types == null || types.isEmpty()
				? Arrays.asList(ExerciseType.values()) : types;
		Map<Integer, KanaItem> kana = catalog.kanaById();
		Map<Integer, WordItem> words = catalog.wordsById();
		return answerStats.findConfusions(userId, effectiveTypes, since == null ? Instant.EPOCH : since, limit)
				.stream()
				.map(row -> toView(row, kana, words))
				.toList();
	}

	private static ConfusionView toView(ConfusionRow row, Map<Integer, KanaItem> kana, Map<Integer, WordItem> words) {
		KanaItem k = kana.get(row.kanaId());
		WordItem w = words.get(row.wordId());
		return switch (row.exerciseType()) {
			case ROMAJI_TO_KANA -> view(row, k.romaji(), k.glyph(), kana.get(row.chosenKanaId()).glyph());
			case KANA_TO_ROMAJI -> view(row, k.glyph(), k.romaji(), kana.get(row.chosenKanaId()).romaji());
			case PL_TO_WORD -> view(row, w.primaryTranslation(), w.kana(), words.get(row.chosenWordId()).kana());
			case WORD_TO_ROMAJI -> view(row, w.kana(), w.romaji(), row.chosenText());
		};
	}

	private static ConfusionView view(ConfusionRow row, String prompt, String expected, String chosen) {
		return new ConfusionView(row.exerciseType(), prompt, expected, chosen, row.count(), row.lastAt());
	}

	/** Kolejne dni z sesją, licząc wstecz od dziś albo (gdy dziś jeszcze nic nie było) od wczoraj. */
	static int streakDays(List<LocalDate> daysDescending, LocalDate today) {
		if (daysDescending.isEmpty() || daysDescending.getFirst().isBefore(today.minusDays(1))) {
			return 0;
		}
		LocalDate expected = daysDescending.getFirst();
		int streak = 0;
		for (LocalDate day : daysDescending) {
			if (!day.equals(expected)) {
				break;
			}
			streak++;
			expected = expected.minusDays(1);
		}
		return streak;
	}

	private List<UserProgress> practised(int userId) {
		return progressRepository.findByUserId(userId).stream().filter(p -> p.getAttempts() > 0).toList();
	}

	private boolean isLearned(UserProgress progress) {
		return progress.getLeitnerBox() >= properties.quiz().learnedBox();
	}

	private Set<Integer> learnedKanaIds(List<UserProgress> practised) {
		return practised.stream()
				.filter(p -> p.getExerciseType() == ExerciseType.KANA_TO_ROMAJI && isLearned(p))
				.map(UserProgress::getItemId)
				.collect(Collectors.toUnmodifiableSet());
	}

	/** Znak jest opanowany, gdy umiem go odczytać: ta sama reguła odblokowuje słowa. */
	private List<KanaState> kanaStates(List<UserProgress> practised, List<KanaItem> items) {
		Set<Integer> learned = learnedKanaIds(practised);
		Map<Integer, List<UserProgress>> byItem = byItem(practised, true);
		return items.stream().map(k -> {
			List<UserProgress> own = byItem.getOrDefault(k.id(), List.of());
			Mastery mastery = own.isEmpty() ? Mastery.NEW
					: learned.contains(k.id()) ? Mastery.LEARNED : Mastery.LEARNING;
			return new KanaState(k, mastery, stats(own));
		}).toList();
	}

	/** Słowo jest opanowane, gdy jest opanowane w obu ćwiczeniach ze słówek. */
	private List<WordState> wordStates(List<UserProgress> practised, List<WordItem> items) {
		Set<Integer> learnedKana = learnedKanaIds(practised);
		Map<Integer, List<UserProgress>> byItem = byItem(practised, false);
		return items.stream().map(w -> {
			List<UserProgress> own = byItem.getOrDefault(w.id(), List.of());
			Mastery mastery = own.isEmpty() ? Mastery.NEW
					: own.stream().filter(this::isLearned).count() == 2 ? Mastery.LEARNED : Mastery.LEARNING;
			return new WordState(w, mastery, learnedKana.containsAll(w.kanaIds()), stats(own));
		}).toList();
	}

	private static Map<Integer, List<UserProgress>> byItem(List<UserProgress> practised, boolean aboutKana) {
		return practised.stream()
				.filter(p -> p.getExerciseType().isAboutKana() == aboutKana)
				.collect(Collectors.groupingBy(UserProgress::getItemId));
	}

	private static List<Stats> stats(List<UserProgress> own) {
		return own.stream()
				.sorted(Comparator.comparing(UserProgress::getExerciseType))
				.map(p -> new Stats(p.getExerciseType(), p.getAttempts(), p.getCorrect(), p.getAccuracy(),
						p.getCurrentStreak(), p.getLeitnerBox(), p.getAvgResponseMs(), p.getLastSeenAt(),
						p.getNextDueAt()))
				.toList();
	}

}
