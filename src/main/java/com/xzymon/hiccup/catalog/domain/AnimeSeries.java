package com.xzymon.hiccup.catalog.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Getter;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Getter
public class AnimeSeries {

	@Id
	private Integer id;

	private String name;

}
