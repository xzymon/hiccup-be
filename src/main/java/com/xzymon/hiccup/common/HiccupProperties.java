package com.xzymon.hiccup.common;

import java.time.Duration;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("hiccup")
public record HiccupProperties(@Valid @NotNull User user, @Valid @NotNull Quiz quiz) {

	public record User(@NotBlank String defaultUsername) {
	}

	/**
	 * @param leitnerIntervals odstęp do kolejnej powtórki dla pudełek 0-5
	 * @param learnedBox       od tego pudełka element uznajemy za opanowany
	 * @param weakAccuracy     poniżej tej skuteczności element jest "słaby"
	 */
	public record Quiz(
			@Min(5) int defaultQuestionCount,
			@NotNull @Size(min = 6, max = 6) List<Duration> leitnerIntervals,
			@Min(1) int learnedBox,
			double weakAccuracy) {
	}

}
