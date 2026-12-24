package com.xzymon.hiccup.progress.domain;

import java.time.Instant;

import com.xzymon.hiccup.common.ExerciseType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import org.hibernate.annotations.JdbcType;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.dialect.type.PostgreSQLEnumJdbcType;
import org.hibernate.type.SqlTypes;

/** Stan opanowania elementu w jednym typie ćwiczenia (agregat, do odtworzenia z {@code question}). */
@Entity
@Getter
public class UserProgress {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Integer userId;

	@Enumerated(EnumType.STRING)
	@JdbcType(PostgreSQLEnumJdbcType.class)
	@Column(columnDefinition = "exercise_type")
	private ExerciseType exerciseType;

	@JdbcTypeCode(SqlTypes.SMALLINT)
	private Integer kanaId;

	private Integer wordId;

	private Integer characterId;

	private int attempts;

	private int correct;

	private int currentStreak;

	@JdbcTypeCode(SqlTypes.SMALLINT)
	private int leitnerBox;

	private Integer avgResponseMs;

	private Instant lastSeenAt;

	private Instant nextDueAt;

	/** Id znaku, słowa albo postaci, zależnie od typu ćwiczenia. */
	public int getItemId() {
		return switch (exerciseType.itemKind()) {
			case KANA -> kanaId;
			case WORD -> wordId;
			case CHARACTER -> characterId;
		};
	}

	public double getAccuracy() {
		return attempts == 0 ? 0 : (double) correct / attempts;
	}

	public void recordAnswer(boolean answeredCorrectly, int responseMs, int newBox, Instant now, Instant dueAt) {
		avgResponseMs = avgResponseMs == null ? responseMs
				: (int) Math.round((avgResponseMs * (double) attempts + responseMs) / (attempts + 1));
		attempts++;
		if (answeredCorrectly) {
			correct++;
			currentStreak++;
		}
		else {
			currentStreak = 0;
		}
		leitnerBox = newBox;
		lastSeenAt = now;
		nextDueAt = dueAt;
	}

}
