package com.xzymon.hiccup.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import lombok.Getter;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcType;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.dialect.type.PostgreSQLEnumJdbcType;
import org.hibernate.type.SqlTypes;

@Entity
@Immutable
@Getter
public class Kana {

	@Id
	@JdbcTypeCode(SqlTypes.SMALLINT)
	private Integer id;

	@Enumerated(EnumType.STRING)
	@JdbcType(PostgreSQLEnumJdbcType.class)
	@Column(columnDefinition = "script_t")
	private Script script;

	private String glyph;

	private String romaji;

	private String romajiKunrei;

	@JdbcTypeCode(SqlTypes.ARRAY)
	@Column(columnDefinition = "text[]")
	private String[] romajiAlt;

	@Enumerated(EnumType.STRING)
	@JdbcType(PostgreSQLEnumJdbcType.class)
	@Column(columnDefinition = "kana_category_t")
	private KanaCategory category;

	private String gojuonRow;

	private String gojuonCol;

	@JdbcTypeCode(SqlTypes.SMALLINT)
	private int sortOrder;

}
