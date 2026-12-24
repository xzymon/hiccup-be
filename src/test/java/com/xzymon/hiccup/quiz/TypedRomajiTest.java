package com.xzymon.hiccup.quiz;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class TypedRomajiTest {

	private static boolean accepts(String expected, String typed) {
		return TypedRomaji.matches(TypedRomaji.clean(typed), List.of(expected));
	}

	@ParameterizedTest
	@ValueSource(strings = { "kin'en", "KIN'EN", " kin’en ", "ｋｉｎ＇ｅｎ", "kin'en!", "kin' en" })
	void ignoresTypingDetails(String typed) {
		assertThat(accepts("kin'en", typed)).isTrue();
	}

	@Test
	void requiresHepburnSpelling() {
		assertThat(accepts("kin'en", "kinen")).isFalse(); // tak zapisuje się きねん
		assertThat(accepts("otousan", "otosan")).isFalse();
		assertThat(accepts("shashin", "syasin")).isFalse();
	}

	@Test
	void ignoresCaseOfExpectedName() {
		assertThat(accepts("Kurosaki Ichigo", "kurosaki ichigo")).isTrue();
		assertThat(accepts("Kurosaki Ichigo", "ichigo kurosaki")).isFalse();
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "   ", " . " })
	void nothingTypedMeansSkipped(String typed) {
		assertThat(TypedRomaji.clean(typed)).isNull();
	}

}
