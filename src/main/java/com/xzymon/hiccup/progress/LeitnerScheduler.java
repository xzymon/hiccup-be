package com.xzymon.hiccup.progress;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import com.xzymon.hiccup.common.HiccupProperties;
import org.springframework.stereotype.Component;

/** System Leitnera: poprawna odpowiedź przenosi element o pudełko wyżej, błędna z powrotem do pudełka 0. */
@Component
public class LeitnerScheduler {

	private final List<Duration> intervals;

	public LeitnerScheduler(HiccupProperties properties) {
		this.intervals = properties.quiz().leitnerIntervals();
	}

	public int nextBox(int currentBox, boolean correct) {
		return correct ? Math.min(currentBox + 1, intervals.size() - 1) : 0;
	}

	public Instant nextDueAt(int box, Instant now) {
		return now.plus(intervals.get(box));
	}

}
