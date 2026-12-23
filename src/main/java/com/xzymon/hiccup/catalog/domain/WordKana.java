package com.xzymon.hiccup.catalog.domain;

import java.io.Serializable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import lombok.Getter;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Immutable
@IdClass(WordKana.Key.class)
@Getter
public class WordKana {

	public record Key(Integer wordId, Integer position) implements Serializable {
	}

	@Id
	@Column(name = "word_id")
	private Integer wordId;

	@Id
	@JdbcTypeCode(SqlTypes.SMALLINT)
	private Integer position;

	@Column(name = "kana_id")
	@JdbcTypeCode(SqlTypes.SMALLINT)
	private Integer kanaId;

}
