package com.xzymon.hiccup.progress.api;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import com.xzymon.hiccup.catalog.api.CatalogMapper;
import com.xzymon.hiccup.catalog.domain.Script;
import com.xzymon.hiccup.common.ExerciseType;
import com.xzymon.hiccup.generated.api.ProgressApi;
import com.xzymon.hiccup.generated.model.CharacterProgressDto;
import com.xzymon.hiccup.generated.model.ConfusionDto;
import com.xzymon.hiccup.generated.model.ExerciseStatsDto;
import com.xzymon.hiccup.generated.model.ExerciseTypeDto;
import com.xzymon.hiccup.generated.model.KanaProgressDto;
import com.xzymon.hiccup.generated.model.MasteryDto;
import com.xzymon.hiccup.generated.model.ProgressSummaryDto;
import com.xzymon.hiccup.generated.model.ScriptDto;
import com.xzymon.hiccup.generated.model.WordProgressDto;
import com.xzymon.hiccup.progress.ProgressService;
import com.xzymon.hiccup.progress.ProgressService.Stats;
import com.xzymon.hiccup.user.CurrentUserProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class ProgressController implements ProgressApi {

	private final ProgressService progress;
	private final CurrentUserProvider currentUser;

	@Override
	public ResponseEntity<ProgressSummaryDto> getProgressSummary() {
		ProgressService.Summary s = progress.summary(currentUser.currentUserId());
		return ResponseEntity.ok(new ProgressSummaryDto()
				.kanaTotal(s.kanaTotal())
				.kanaLearned(s.kanaLearned())
				.kanaLearning(s.kanaLearning())
				.wordsTotal(s.wordsTotal())
				.wordsUnlocked(s.wordsUnlocked())
				.wordsLearned(s.wordsLearned())
				.charactersTotal(s.charactersTotal())
				.charactersUnlocked(s.charactersUnlocked())
				.charactersLearned(s.charactersLearned())
				.dueNow(s.dueNow())
				.answersTotal(s.answersTotal())
				.accuracyLast7Days(s.accuracyLast7Days())
				.currentStreakDays(s.currentStreakDays()));
	}

	@Override
	public ResponseEntity<List<KanaProgressDto>> getKanaProgress(ScriptDto script) {
		return ResponseEntity.ok(progress.kanaProgress(currentUser.currentUserId(), Script.valueOf(script.name()))
				.stream()
				.map(k -> new KanaProgressDto()
						.kana(CatalogMapper.toDto(k.kana()))
						.mastery(MasteryDto.valueOf(k.mastery().name()))
						.stats(k.stats().stream().map(ProgressController::toDto).toList()))
				.toList());
	}

	@Override
	public ResponseEntity<List<WordProgressDto>> getWordProgress(Integer topicId) {
		return ResponseEntity.ok(progress.wordProgress(currentUser.currentUserId(), topicId).stream()
				.map(w -> new WordProgressDto()
						.word(CatalogMapper.toDto(w.word()))
						.mastery(MasteryDto.valueOf(w.mastery().name()))
						.unlocked(w.unlocked())
						.stats(w.stats().stream().map(ProgressController::toDto).toList()))
				.toList());
	}

	@Override
	public ResponseEntity<List<CharacterProgressDto>> getCharacterProgress(Integer seriesId) {
		return ResponseEntity.ok(progress.characterProgress(currentUser.currentUserId(), seriesId).stream()
				.map(c -> new CharacterProgressDto()
						.character(CatalogMapper.toDto(c.character()))
						.mastery(MasteryDto.valueOf(c.mastery().name()))
						.unlocked(c.unlocked())
						.stats(c.stats().stream().map(ProgressController::toDto).toList()))
				.toList());
	}

	@Override
	public ResponseEntity<List<ConfusionDto>> getConfusions(List<ExerciseTypeDto> exerciseType, OffsetDateTime since,
			Integer limit) {
		List<ExerciseType> types = exerciseType == null ? null
				: exerciseType.stream().map(t -> ExerciseType.valueOf(t.name())).toList();
		Instant from = since == null ? null : since.toInstant();
		return ResponseEntity.ok(progress.confusions(currentUser.currentUserId(), types, from, limit).stream()
				.map(c -> new ConfusionDto()
						.exerciseType(ExerciseTypeDto.valueOf(c.exerciseType().name()))
						.prompt(c.prompt())
						.expected(c.expected())
						.chosen(c.chosen())
						.count(c.count())
						.lastAt(c.lastAt().atOffset(ZoneOffset.UTC)))
				.toList());
	}

	private static ExerciseStatsDto toDto(Stats s) {
		return new ExerciseStatsDto()
				.exerciseType(ExerciseTypeDto.valueOf(s.exerciseType().name()))
				.attempts(s.attempts())
				.correct(s.correct())
				.accuracy(s.accuracy())
				.currentStreak(s.currentStreak())
				.leitnerBox(s.leitnerBox())
				.avgResponseMs(s.avgResponseMs())
				.lastSeenAt(s.lastSeenAt().atOffset(ZoneOffset.UTC))
				.nextDueAt(s.nextDueAt().atOffset(ZoneOffset.UTC));
	}

}
