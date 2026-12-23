package com.xzymon.hiccup.quiz.domain;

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
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcType;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.dialect.type.PostgreSQLEnumJdbcType;
import org.hibernate.type.SqlTypes;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class QuestionOption {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "question_id")
	private Question question;

	@JdbcTypeCode(SqlTypes.SMALLINT)
	private int position;

	@Column(name = "is_correct")
	private boolean correct;

	@JdbcTypeCode(SqlTypes.SMALLINT)
	private Integer optionKanaId;

	private Integer optionWordId;

	private String optionText;

	@Enumerated(EnumType.STRING)
	@JdbcType(PostgreSQLEnumJdbcType.class)
	@Column(columnDefinition = "distractor_t")
	private DistractorKind distractorKind;

	QuestionOption(Question question, int position, AnswerOption option) {
		this.question = question;
		this.position = position;
		this.correct = option.isCorrect();
		this.optionKanaId = option.kanaId();
		this.optionWordId = option.wordId();
		this.optionText = option.text();
		this.distractorKind = option.distractorKind();
	}

}
