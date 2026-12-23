package com.xzymon.hiccup.progress;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import com.xzymon.hiccup.common.HiccupProperties;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ProgressRulesTest {

	private final LeitnerScheduler scheduler = new LeitnerScheduler(new HiccupProperties(
			new HiccupProperties.User("me"), new HiccupProperties.Quiz(20,
					Stream.of(0, 1, 3, 7, 14, 30).map(Duration::ofDays).toList(), 2, 0.7)));

	@Test
	void correctAnswerMovesUpAndMistakeResets() {
		assertThat(scheduler.nextBox(0, true)).isEqualTo(1);
		assertThat(scheduler.nextBox(5, true)).isEqualTo(5);
		assertThat(scheduler.nextBox(4, false)).isZero();
	}

	@Test
	void intervalDependsOnBox() {
		Instant now = Instant.parse("2026-01-10T12:00:00Z");
		assertThat(scheduler.nextDueAt(0, now)).isEqualTo(now);
		assertThat(scheduler.nextDueAt(3, now)).isEqualTo(now.plus(Duration.ofDays(7)));
	}

	@Test
	void streakCountsConsecutiveDaysUntilTodayOrYesterday() {
		LocalDate today = LocalDate.of(2026, 1, 10);
		assertThat(ProgressService.streakDays(List.of(), today)).isZero();
		assertThat(ProgressService.streakDays(List.of(today, today.minusDays(1), today.minusDays(3)), today)).isEqualTo(2);
		assertThat(ProgressService.streakDays(List.of(today.minusDays(1)), today)).isEqualTo(1);
		assertThat(ProgressService.streakDays(List.of(today.minusDays(2)), today)).isZero();
	}

}
