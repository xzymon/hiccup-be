package com.xzymon.hiccup.catalog.domain;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import lombok.Getter;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Immutable
@Getter
public class Word {

	@Id
	private Integer id;

	private String kana;

	private String romaji;

	private String romajiKunrei;

	@JdbcTypeCode(SqlTypes.ARRAY)
	@Column(columnDefinition = "text[]")
	private String[] romajiAlt;

	@JdbcTypeCode(SqlTypes.SMALLINT)
	private int difficulty;

	private String notes;

	/** Zwrot z kilku słów rozdzielonych spacją. */
	@Column(name = "is_phrase")
	private boolean phrase;

	/** Główne tłumaczenie jest pierwsze. */
	@OneToMany(mappedBy = "word")
	@OrderBy("primary DESC, id")
	@Fetch(FetchMode.SUBSELECT)
	private List<WordTranslation> translations = new ArrayList<>();

	@ManyToMany
	@JoinTable(name = "word_topic", joinColumns = @JoinColumn(name = "word_id"),
			inverseJoinColumns = @JoinColumn(name = "topic_id"))
	@OrderBy("id")
	@Fetch(FetchMode.SUBSELECT)
	private Set<Topic> topics = new LinkedHashSet<>();

}
