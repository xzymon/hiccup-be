package com.xzymon.hiccup.quiz.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.xzymon.hiccup.common.ExerciseType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import org.hibernate.annotations.JdbcType;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.dialect.type.PostgreSQLEnumJdbcType;
import org.hibernate.type.SqlTypes;

/** Pytanie wraz z odpowiedzią; pola odpowiedzi są puste do czasu jej udzielenia. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Question {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "session_id")
	private QuizSession session;

	@JdbcTypeCode(SqlTypes.SMALLINT)
	private int ordinal;

	private Integer userId;

	@Enumerated(EnumType.STRING)
	@JdbcType(PostgreSQLEnumJdbcType.class)
	@Column(columnDefinition = "exercise_type")
	private ExerciseType exerciseType;

	@JdbcTypeCode(SqlTypes.SMALLINT)
	private Integer kanaId;

	private Integer wordId;

	@Column(name = "is_correct")
	private Boolean correct;

	private Long chosenOptionId;

	private Integer responseMs;

	private Instant answeredAt;

	@OneToMany(mappedBy = "question", cascade = CascadeType.PERSIST)
	@OrderBy("position")
	@Fetch(FetchMode.SUBSELECT)
	private List<QuestionOption> options = new ArrayList<>();

	Question(QuizSession session, int ordinal, ExerciseType exerciseType, int itemId) {
		this.session = session;
		this.ordinal = ordinal;
		this.userId = session.getUserId();
		this.exerciseType = exerciseType;
		if (exerciseType.isAboutKana()) {
			this.kanaId = itemId;
		}
		else {
			this.wordId = itemId;
		}
	}

	/** Id znaku albo słowa, zależnie od typu ćwiczenia. */
	public int getItemId() {
		return exerciseType.isAboutKana() ? kanaId : wordId;
	}

	public void addOption(AnswerOption option) {
		options.add(new QuestionOption(this, options.size() + 1, option));
	}

	public boolean isAnswered() {
		return answeredAt != null;
	}

	public QuestionOption getCorrectOption() {
		return options.stream().filter(QuestionOption::isCorrect).findFirst().orElseThrow();
	}

	/** Zapisuje odpowiedź; {@code chosen} = null oznacza pominięcie (błąd). */
	public void answer(QuestionOption chosen, int responseMs, Instant now) {
		this.chosenOptionId = chosen == null ? null : chosen.getId();
		this.correct = chosen != null && chosen.isCorrect();
		this.responseMs = responseMs;
		this.answeredAt = now;
	}

}
