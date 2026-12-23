package com.xzymon.hiccup.progress;

import java.util.List;

import com.jayway.jsonpath.JsonPath;
import com.xzymon.hiccup.IntegrationTest;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProgressApiIT extends IntegrationTest {

	/** Sesja z 5 pytań (あ-お): pierwsze błędnie, reszta poprawnie. */
	private String playSession(String type) throws Exception {
		String json = mvc.perform(post("/api/sessions").contentType(APPLICATION_JSON)
				.content("{\"exerciseTypes\": [\"%s\"], \"questionCount\": 5, \"includeLockedWords\": true}".formatted(type)))
				.andReturn().getResponse().getContentAsString();
		Object session = JsonPath.read(json, "$.id");
		List<Object> ids = JsonPath.read(json, "$.questions[*].id");
		for (int i = 0; i < ids.size(); i++) {
			long option = jdbc.sql("SELECT id FROM question_option WHERE question_id = :q AND is_correct = :c LIMIT 1")
					.param("q", ids.get(i)).param("c", i > 0).query(Long.class).single();
			mvc.perform(post("/api/sessions/{s}/questions/{q}/answer", session, ids.get(i))
					.contentType(APPLICATION_JSON)
					.content("{\"optionId\": %d, \"responseMs\": 1500}".formatted(option))).andExpect(status().isOk());
		}
		return json;
	}

	@Test
	void emptySummary() throws Exception {
		mvc.perform(get("/api/progress/summary")).andExpect(status().isOk())
				.andExpect(jsonPath("$.kanaTotal").value(104))
				.andExpect(jsonPath("$.wordsTotal").value(109))
				.andExpect(jsonPath("$.wordsUnlocked").value(0))
				.andExpect(jsonPath("$.answersTotal").value(0))
				.andExpect(jsonPath("$.accuracyLast7Days").doesNotExist())
				.andExpect(jsonPath("$.currentStreakDays").value(0));
	}

	@Test
	void summaryAfterSession() throws Exception {
		playSession("KANA_TO_ROMAJI");
		mvc.perform(get("/api/progress/summary"))
				.andExpect(jsonPath("$.kanaLearning").value(5))
				.andExpect(jsonPath("$.kanaLearned").value(0))
				.andExpect(jsonPath("$.dueNow").value(1))
				.andExpect(jsonPath("$.answersTotal").value(5))
				.andExpect(jsonPath("$.accuracyLast7Days").value(0.8))
				.andExpect(jsonPath("$.currentStreakDays").value(1));
	}

	@Test
	void kanaAndWordProgress() throws Exception {
		learnAllKana();
		mvc.perform(get("/api/progress/kana")).andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(104)))
				.andExpect(jsonPath("$[0].mastery").value("LEARNED"))
				.andExpect(jsonPath("$[0].stats[0].exerciseType").value("KANA_TO_ROMAJI"))
				.andExpect(jsonPath("$[0].stats[0].accuracy").value(1.0));
		playSession("PL_TO_WORD");
		mvc.perform(get("/api/progress/words")).andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(109)))
				.andExpect(jsonPath("$[?(@.unlocked == true)]", hasSize(109)))
				.andExpect(jsonPath("$[?(@.mastery == 'LEARNING')]", hasSize(5)));
	}

	@Test
	void confusionsForEveryExerciseType() throws Exception {
		for (String type : List.of("ROMAJI_TO_KANA", "KANA_TO_ROMAJI", "PL_TO_WORD", "WORD_TO_ROMAJI")) {
			String json = playSession(type);
			mvc.perform(get("/api/progress/confusions").param("exerciseType", type)).andExpect(status().isOk())
					.andExpect(jsonPath("$", hasSize(1)))
					.andExpect(jsonPath("$[0].exerciseType").value(type))
					.andExpect(jsonPath("$[0].prompt").value(JsonPath.<String>read(json, "$.questions[0].prompt")))
					.andExpect(jsonPath("$[0].chosen").isNotEmpty())
					.andExpect(jsonPath("$[0].count").value(1));
		}
		mvc.perform(get("/api/progress/confusions")).andExpect(jsonPath("$", hasSize(4)));
		mvc.perform(get("/api/progress/confusions").param("limit", "2")).andExpect(jsonPath("$", hasSize(2)));
		mvc.perform(get("/api/progress/confusions").param("since", "2999-01-01T00:00:00Z"))
				.andExpect(jsonPath("$", hasSize(0)));
		mvc.perform(get("/api/progress/confusions").param("limit", "0")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("limit"));
	}

}
