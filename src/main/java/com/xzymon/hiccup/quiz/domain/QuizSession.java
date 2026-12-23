package com.xzymon.hiccup.quiz.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.xzymon.hiccup.common.ExerciseType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnTransformer;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class QuizSession {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Integer userId;

	@Getter(AccessLevel.NONE)
	@JdbcTypeCode(SqlTypes.ARRAY)
	@Column(columnDefinition = "exercise_type[]")
	@ColumnTransformer(read = "exercise_types::text[]", write = "?::exercise_type[]")
	private String[] exerciseTypes;

	@JdbcTypeCode(SqlTypes.JSON)
	private SessionConfig config;

	private Instant startedAt;

	private Instant finishedAt;

	@OneToMany(mappedBy = "session", cascade = CascadeType.PERSIST)
	@OrderBy("ordinal")
	private List<Question> questions = new ArrayList<>();

	public QuizSession(int userId, List<ExerciseType> exerciseTypes, SessionConfig config, Instant startedAt) {
		this.userId = userId;
		this.exerciseTypes = exerciseTypes.stream().map(Enum::name).toArray(String[]::new);
		this.config = config;
		this.startedAt = startedAt;
	}

	public List<ExerciseType> getExerciseTypes() {
		return Arrays.stream(exerciseTypes).map(ExerciseType::valueOf).toList();
	}

	/** Dodaje pytanie na koniec sesji (numeracja od 1). */
	public Question addQuestion(ExerciseType type, int itemId) {
		Question question = new Question(this, questions.size() + 1, type, itemId);
		questions.add(question);
		return question;
	}

	public boolean isFinished() {
		return finishedAt != null;
	}

	/** Ponowne zakończenie niczego nie zmienia. */
	public void finish(Instant now) {
		if (finishedAt == null) {
			finishedAt = now;
		}
	}

}
