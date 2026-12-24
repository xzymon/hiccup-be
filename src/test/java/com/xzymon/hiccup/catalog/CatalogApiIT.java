package com.xzymon.hiccup.catalog;

import com.xzymon.hiccup.IntegrationTest;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CatalogApiIT extends IntegrationTest {

	@Test
	void listsKanaInLearningOrder() throws Exception {
		mvc.perform(get("/api/kana")).andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(104)))
				.andExpect(jsonPath("$[0].glyph").value("あ"))
				.andExpect(jsonPath("$[45].glyph").value("ん"))
				.andExpect(jsonPath("$[45].gojuonCol").doesNotExist());
	}

	@Test
	void filtersKanaByCategoriesAndScript() throws Exception {
		mvc.perform(get("/api/kana").param("category", "DAKUTEN", "HANDAKUTEN"))
				.andExpect(jsonPath("$", hasSize(25)));
		mvc.perform(get("/api/kana").param("script", "KATAKANA")).andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void filtersWordsByTopicAndKana() throws Exception {
		int topicId = jdbc.sql("SELECT id FROM topic WHERE name = 'zwierzęta'").query(Integer.class).single();
		int kanaId = jdbc.sql("SELECT id FROM kana WHERE glyph = 'ね'").query(Integer.class).single();
		mvc.perform(get("/api/words").param("topicId", "" + topicId).param("containsKanaId", "" + kanaId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].kana", hasItems("ねこ", "ねずみ", "きつね")))
				.andExpect(jsonPath("$[*].kana", everyItem(containsString("ね"))))
				.andExpect(jsonPath("$[*].topicIds", everyItem(hasItem(topicId))));
	}

	@Test
	void primaryTranslationIsFirst() throws Exception {
		mvc.perform(get("/api/words"))
				.andExpect(jsonPath("$[?(@.kana == 'ちかてつ')].translations[0]").value("metro"))
				.andExpect(jsonPath("$[?(@.kana == 'ちかてつ')].romajiKunrei").value("tikatetu"));
	}

	@Test
	void marksPhrases() throws Exception {
		mvc.perform(get("/api/words"))
				.andExpect(jsonPath("$[?(@.phrase == true)]", hasSize(count("word WHERE is_phrase"))))
				.andExpect(jsonPath("$[?(@.kana == 'これ は ねこ です')].romaji").value("kore wa neko desu"))
				.andExpect(jsonPath("$[?(@.kana == 'ねこ')].phrase").value(false));
	}

	@Test
	void listsTopicsWithWordCount() throws Exception {
		mvc.perform(get("/api/topics")).andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(count("topic"))))
				.andExpect(jsonPath("$[*].wordCount", everyItem(greaterThan(0))));
	}

	@Test
	void reportsInvalidParameterAsProblem() throws Exception {
		mvc.perform(get("/api/kana").param("script", "KANJI")).andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith("application/problem+json"));
	}

	@Test
	void servesContract() throws Exception {
		mvc.perform(get("/hiccup-api.yaml")).andExpect(status().isOk())
				.andExpect(content().string(containsString("title: Hiccup API")));
	}

	@Test
	void listsSeriesAndCharacters() throws Exception {
		mvc.perform(get("/api/series")).andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(count("anime_series"))))
				.andExpect(jsonPath("$[*].name", hasItems("Bleach", "Jujutsu Kaisen", "Youkoso")))
				.andExpect(jsonPath("$[*].characterCount", everyItem(greaterThan(0))));
		int bleach = jdbc.sql("SELECT id FROM anime_series WHERE name = 'Bleach'").query(Integer.class).single();
		mvc.perform(get("/api/characters").param("seriesId", "" + bleach)).andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(count("anime_character WHERE series_id = " + bleach))))
				.andExpect(jsonPath("$[0].familyKana").value("くろさき"))
				.andExpect(jsonPath("$[0].givenKana").value("いちご"))
				.andExpect(jsonPath("$[0].kana").value("くろさき いちご"))
				.andExpect(jsonPath("$[0].romaji").value("Kurosaki Ichigo"))
				.andExpect(jsonPath("$[0].imagePath").value("bleach/kurosaki-ichigo.png"));
	}

}
