package com.xzymon.hiccup.catalog.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Getter
public class AnimeCharacter {

	@Id
	private Integer id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "series_id")
	private AnimeSeries series;

	/** Nazwisko; null, gdy postać ma tylko imię. */
	private String familyKana;

	private String givenKana;

	private String romaji;

	private String romajiKunrei;

	/** Ścieżka na serwerze obrazków; null, gdy postać nie ma obrazka. */
	private String imagePath;

}
