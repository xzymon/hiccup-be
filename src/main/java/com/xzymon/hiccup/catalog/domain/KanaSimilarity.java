package com.xzymon.hiccup.catalog.domain;

import java.io.Serializable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import lombok.Getter;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcType;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.dialect.type.PostgreSQLEnumJdbcType;
import org.hibernate.type.SqlTypes;

@Entity
@Immutable
@IdClass(KanaSimilarity.Key.class)
@Getter
public class KanaSimilarity {

	public record Key(Integer kanaAId, Integer kanaBId, SimilarityKind kind) implements Serializable {
	}

	@Id
	@Column(name = "kana_a_id")
	@JdbcTypeCode(SqlTypes.SMALLINT)
	private Integer kanaAId;

	@Id
	@Column(name = "kana_b_id")
	@JdbcTypeCode(SqlTypes.SMALLINT)
	private Integer kanaBId;

	@Id
	@Enumerated(EnumType.STRING)
	@JdbcType(PostgreSQLEnumJdbcType.class)
	@Column(columnDefinition = "similarity_t")
	private SimilarityKind kind;

	@JdbcTypeCode(SqlTypes.SMALLINT)
	private int weight;

}
