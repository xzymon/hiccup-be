package com.xzymon.hiccup.quiz;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.jayway.jsonpath.JsonPath;
import com.xzymon.hiccup.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class QuizApiIT extends IntegrationTest {

	private ResultActions create(String body) throws Exception {
		return mvc.perform(post("/api/sessions").contentType(APPLICATION_JSON).content(body));
	}

	private String created(String body) throws Exception {
		return create(body).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
	}

	private ResultActions answer(Object sessionId, Object questionId, String body) throws Exception {
		return mvc.perform(post("/api/sessions/{s}/questions/{q}/answer", sessionId, questionId)
				.contentType(APPLICATION_JSON).content(body));
	}

	private long optionId(Object questionId, boolean correct) {
		return jdbc.sql("SELECT id FROM question_option WHERE question_id = :q AND is_correct = :c LIMIT 1")
				.param("q", questionId).param("c", correct).query(Long.class).single();
	}

	@Test
	void createsSessionWithDefaultsAndHidesCorrectOption() throws Exception {
		String json = create("""
				{"exerciseTypes": ["ROMAJI_TO_KANA", "KANA_TO_ROMAJI"]}""")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.questions", hasSize(20)))
				.andExpect(jsonPath("$.finishedAt").doesNotExist())
				.andExpect(jsonPath("$.questions[0].ordinal").value(1))
				.andExpect(jsonPath("$.questions[0].options", hasSize(4)))
				.andExpect(jsonPath("$.questions[0].result").doesNotExist())
				.andReturn().getResponse().getContentAsString();
		assertThat(json).doesNotContain("orrect");
		Object id = JsonPath.read(json, "$.id");
		create("""
				{"exerciseTypes": ["ROMAJI_TO_KANA"]}""")
				.andExpect(header().string("Location", "/api/sessions/" + (((Number) id).longValue() + 1)));
	}

	/** Dla całego słownika: komplet różnych opcji i dokładnie jedna, która pasuje do pytania. */
	@ParameterizedTest
	@ValueSource(strings = { "ROMAJI_TO_KANA", "KANA_TO_ROMAJI", "PL_TO_WORD", "WORD_TO_ROMAJI" })
	void everyQuestionIsUnambiguous(String type) throws Exception {
		Set<String> asked = new HashSet<>();
		int prompts = switch (type) {
			case "ROMAJI_TO_KANA" -> 102; // 104 znaki, ale じ/ぢ, ず/づ mają wspólne romaji
			case "KANA_TO_ROMAJI" -> 104;
			case "PL_TO_WORD" -> jdbc.sql("""
					SELECT count(DISTINCT t.text) FROM word w
					JOIN word_translation t ON t.word_id = w.id AND t.is_primary WHERE NOT w.is_phrase""")
					.query(Integer.class).single();
			default -> count("word WHERE NOT is_phrase");
		};
		int items = type.contains("WORD") ? count("word WHERE NOT is_phrase") : 104;
		for (int asking = 0; asking < items; asking += 100) {
			String json = created("""
					{"exerciseTypes": ["%s"], "questionCount": 100, "includeLockedWords": true}""".formatted(type));
			List<Map<String, Object>> questions = JsonPath.read(json, "$.questions");
			assertThat(questions).isNotEmpty();
			for (Map<String, Object> question : questions) {
				List<String> labels = JsonPath.read(question, "$.options[*].label");
				assertThat(labels).as("%s", question).hasSize(type.contains("WORD") ? 3 : 4).doesNotHaveDuplicates();
				asked.add((String) question.get("prompt"));
			}
			// opanowane i jeszcze nie do powtórki, więc następna sesja bierze resztę słownika
			questions.forEach(q -> jdbc.sql("""
					INSERT INTO user_progress (user_id, exercise_type, kana_id, word_id, attempts, correct, next_due_at)
					SELECT user_id, exercise_type, kana_id, word_id, 1, 1, now() + interval '1 day' FROM question WHERE id = :q
					ON CONFLICT DO NOTHING""").param("q", q.get("id")).update());
		}
		assertThat(asked).hasSize(prompts);
		assertThat(jdbc.sql("SELECT count(*) FROM question_option GROUP BY question_id, is_correct HAVING is_correct AND count(*) <> 1")
				.query(Long.class).list()).isEmpty();
		assertThat(jdbc.sql("""
				SELECT count(*) FROM question q
				JOIN question_option o ON o.question_id = q.id AND NOT o.is_correct
				JOIN kana asked ON asked.id = q.kana_id
				JOIN kana shown ON shown.id = o.option_kana_id
				WHERE asked.romaji = shown.romaji""").query(Long.class).single()).isZero();
		assertThat(jdbc.sql("""
				SELECT count(*) FROM question q
				JOIN question_option o ON o.question_id = q.id AND NOT o.is_correct
				JOIN word_translation asked ON asked.word_id = q.word_id
				JOIN word_translation shown ON shown.word_id = o.option_word_id
				WHERE asked.text = shown.text""").query(Long.class).single()).isZero();
	}

	@Test
	void answersQuestionsAndResumesSession() throws Exception {
		String json = created("""
				{"exerciseTypes": ["KANA_TO_ROMAJI"], "questionCount": 5, "kanaOptionCount": 3}""");
		Object session = JsonPath.read(json, "$.id");
		List<Object> ids = JsonPath.read(json, "$.questions[*].id");
		long good = optionId(ids.get(0), true);
		long bad = optionId(ids.get(1), false);

		answer(session, ids.get(0), "{\"optionId\": %d, \"responseMs\": 1000}".formatted(good))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.correct").value(true))
				.andExpect(jsonPath("$.correctOptionId").value(good))
				.andExpect(jsonPath("$.feedback.translations").doesNotExist());
		answer(session, ids.get(1), "{\"optionId\": %d, \"responseMs\": 3000}".formatted(bad))
				.andExpect(jsonPath("$.correct").value(false))
				.andExpect(jsonPath("$.chosenOptionId").value(bad));
		answer(session, ids.get(2), "{\"responseMs\": 2000}")
				.andExpect(jsonPath("$.correct").value(false))
				.andExpect(jsonPath("$.chosenOptionId").doesNotExist());

		mvc.perform(get("/api/sessions/{id}", session)).andExpect(status().isOk())
				.andExpect(jsonPath("$.questions[0].result.correct").value(true))
				.andExpect(jsonPath("$.questions[3].result").doesNotExist());

		mvc.perform(post("/api/sessions/{id}/finish", session)).andExpect(status().isOk())
				.andExpect(jsonPath("$.questionCount").value(5))
				.andExpect(jsonPath("$.answeredCount").value(3))
				.andExpect(jsonPath("$.correctCount").value(1))
				.andExpect(jsonPath("$.avgResponseMs").value(2000))
				.andExpect(jsonPath("$.mistakes", hasSize(2)))
				.andExpect(jsonPath("$.mistakes[1].chosenLabel").doesNotExist());
		String first = finishedAt(session);
		assertThat(finishedAt(session)).isEqualTo(first);

		answer(session, ids.get(3), "{\"responseMs\": 1}").andExpect(status().isConflict())
				.andExpect(content().contentTypeCompatibleWith("application/problem+json"));
	}

	private String finishedAt(Object session) throws Exception {
		return JsonPath.read(mvc.perform(post("/api/sessions/{id}/finish", session)).andReturn().getResponse()
				.getContentAsString(), "$.finishedAt");
	}

	@Test
	void feedbackShowsKunreiOnlyWhenDifferent() throws Exception {
		makeWordsDue("WORD_TO_ROMAJI", "ちかてつ", "ねこ");
		String json = created("""
				{"exerciseTypes": ["WORD_TO_ROMAJI"], "questionCount": 100, "includeLockedWords": true}""");
		Object session = JsonPath.read(json, "$.id");
		for (String word : List.of("ちかてつ", "ねこ")) {
			List<Object> ids = JsonPath.read(json, "$.questions[?(@.prompt == '" + word + "')].id");
			ResultActions result = answer(session, ids.getFirst(), "{\"responseMs\": 1}").andExpect(status().isOk());
			if (word.equals("ねこ")) {
				result.andExpect(jsonPath("$.feedback.romajiKunrei").doesNotExist())
						.andExpect(jsonPath("$.feedback.translations[0]").value("kot"));
			}
			else {
				result.andExpect(jsonPath("$.feedback.romajiKunrei").value("tikatetu"));
			}
		}
	}

	@Test
	void rejectsWrongRequests() throws Exception {
		create("{\"exerciseTypes\": [], \"questionCount\": 3}").andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith("application/problem+json"))
				.andExpect(jsonPath("$.errors", hasSize(2)));
		create("{\"exerciseTypes\": [\"NOPE\"]}").andExpect(status().isBadRequest());
		mvc.perform(get("/api/sessions").param("size", "0")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("size"));
		mvc.perform(get("/api/sessions/999")).andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith("application/problem+json"));

		String json = created("{\"exerciseTypes\": [\"KANA_TO_ROMAJI\"], \"questionCount\": 5}");
		Object session = JsonPath.read(json, "$.id");
		List<Object> ids = JsonPath.read(json, "$.questions[*].id");
		answer(session, ids.get(0), "{\"optionId\": %d, \"responseMs\": 1}".formatted(optionId(ids.get(1), true)))
				.andExpect(status().isBadRequest());
		answer(session, 999999, "{\"responseMs\": 1}").andExpect(status().isNotFound());
		answer(session, ids.get(0), "{\"responseMs\": -1}").andExpect(status().isBadRequest());
		answer(session, ids.get(0), "{}").andExpect(status().isBadRequest());
	}

	@Test
	void acceptsOnlyOneOfConcurrentAnswers() throws Exception {
		String json = created("{\"exerciseTypes\": [\"KANA_TO_ROMAJI\"], \"questionCount\": 5}");
		Object session = JsonPath.read(json, "$.id");
		Object question = JsonPath.read(json, "$.questions[0].id");
		Callable<Integer> call = () -> answer(session, question, "{\"responseMs\": 1}").andReturn().getResponse().getStatus();
		try (ExecutorService executor = Executors.newFixedThreadPool(4)) {
			List<Integer> statuses = executor.invokeAll(List.of(call, call, call, call)).stream()
					.map(Future::resultNow).sorted().toList();
			assertThat(statuses).containsExactly(200, 409, 409, 409);
		}
		assertThat(jdbc.sql("SELECT attempts FROM user_progress").query(Integer.class).list()).containsExactly(1);
	}

	@Test
	void wordsAreLockedUntilTheirKanaAreLearned() throws Exception {
		String body = "{\"exerciseTypes\": [\"PL_TO_WORD\"], \"questionCount\": 10}";
		create(body).andExpect(status().isUnprocessableContent())
				.andExpect(content().contentTypeCompatibleWith("application/problem+json"));
		learnAllKana();
		create(body).andExpect(status().isCreated()).andExpect(jsonPath("$.questions", hasSize(10)));
	}

	@Test
	void respectsKanaCategoriesAndTopics() throws Exception {
		String kana = created("""
				{"exerciseTypes": ["KANA_TO_ROMAJI"], "questionCount": 20, "kanaCategories": ["HANDAKUTEN"]}""");
		Set<String> prompts = new HashSet<>(JsonPath.<List<String>>read(kana, "$.questions[*].prompt"));
		assertThat(prompts).containsExactlyInAnyOrder("ぱ", "ぴ", "ぷ", "ぺ", "ぽ");

		int topic = jdbc.sql("SELECT id FROM topic WHERE name = 'liczby'").query(Integer.class).single();
		create("""
				{"exerciseTypes": ["PL_TO_WORD"], "questionCount": 50, "topicIds": [%d], "includeLockedWords": true}"""
				.formatted(topic)).andExpect(jsonPath("$.questions", hasSize(Math.min(50, count("word_topic WHERE topic_id = " + topic)))));
	}

	@Test
	void listsSessionsFromNewest() throws Exception {
		mvc.perform(get("/api/sessions")).andExpect(status().isOk()).andExpect(jsonPath("$.items", hasSize(0)));
		created("{\"exerciseTypes\": [\"KANA_TO_ROMAJI\"], \"questionCount\": 5}");
		String newest = created("{\"exerciseTypes\": [\"ROMAJI_TO_KANA\"], \"questionCount\": 6}");
		mvc.perform(get("/api/sessions").param("size", "1")).andExpect(status().isOk())
				.andExpect(jsonPath("$.totalItems").value(2))
				.andExpect(jsonPath("$.items", hasSize(1)))
				.andExpect(jsonPath("$.items[0].id").value(JsonPath.<Object>read(newest, "$.id")))
				.andExpect(jsonPath("$.items[0].questionCount").value(6))
				.andExpect(jsonPath("$.items[0].answeredCount").value(0));
	}

	private String typedSession() throws Exception {
		return created("""
				{"exerciseTypes": ["WORD_TO_ROMAJI_TYPED"], "questionCount": 100, "includeLockedWords": true}""");
	}

	@Test
	void typedExerciseAsksForWordsAndPhrasesWithoutOptions() throws Exception {
		makeWordsDue("WORD_TO_ROMAJI_TYPED", "ねこ", "しろい いぬ");
		String json = typedSession();
		assertThat(JsonPath.<List<String>>read(json, "$.questions[*].answerMode")).hasSize(100).containsOnly("TEXT");
		assertThat(JsonPath.<List<List<Object>>>read(json, "$.questions[*].options")).allMatch(List::isEmpty);
		assertThat(JsonPath.<List<String>>read(json, "$.questions[*].prompt"))
				.anyMatch(p -> p.contains(" ")).anyMatch(p -> !p.contains(" "));
		assertThat(json).doesNotContain("orrect");
	}

	@Test
	void checksTypedAnswers() throws Exception {
		makeWordsDue("WORD_TO_ROMAJI_TYPED", "これ は ねこ です", "みず を ください", "おはよう ございます", "すし を たべます",
				"しろい いぬ");
		int topic = jdbc.sql("SELECT id FROM topic WHERE name = 'zwroty'").query(Integer.class).single();
		String json = created("""
				{"exerciseTypes": ["WORD_TO_ROMAJI_TYPED"], "questionCount": 50, "topicIds": [%d],
				 "includeLockedWords": true}""".formatted(topic));
		Object session = JsonPath.read(json, "$.id");

		typed(session, json, "これ は ねこ です", " Kore wa NEKO desu. ")
				.andExpect(jsonPath("$.correct").value(true))
				.andExpect(jsonPath("$.answerText").value("kore wa neko desu"))
				.andExpect(jsonPath("$.correctOptionId").doesNotExist())
				.andExpect(jsonPath("$.feedback.translations[0]").value("to jest kot"));
		typed(session, json, "みず を ください", "mizu wo kudasai").andExpect(jsonPath("$.correct").value(true));
		typed(session, json, "おはよう ございます", "ohayougozaimasu").andExpect(jsonPath("$.correct").value(true));
		// Kunrei to nie Hepburn
		typed(session, json, "すし を たべます", "susi o tabemasu").andExpect(jsonPath("$.correct").value(false))
				.andExpect(jsonPath("$.feedback.romaji").value("sushi o tabemasu"))
				.andExpect(jsonPath("$.feedback.romajiKunrei").value("susi o tabemasu"));
		typed(session, json, "しろい いぬ", "   ").andExpect(jsonPath("$.correct").value(false))
				.andExpect(jsonPath("$.answerText").doesNotExist());

		mvc.perform(get("/api/sessions/{id}/summary", session)).andExpect(jsonPath("$.correctCount").value(3))
				.andExpect(jsonPath("$.mistakes", hasSize(2)))
				.andExpect(jsonPath("$.mistakes[?(@.prompt == 'すし を たべます')].chosenLabel").value("susi o tabemasu"))
				.andExpect(jsonPath("$.mistakes[?(@.prompt == 'すし を たべます')].correctLabel").value("sushi o tabemasu"));
	}

	private ResultActions typed(Object session, String json, String prompt, String text) throws Exception {
		List<Object> ids = JsonPath.read(json, "$.questions[?(@.prompt == '" + prompt + "')].id");
		return answer(session, ids.getFirst(), "{\"text\": \"%s\", \"responseMs\": 10}".formatted(text))
				.andExpect(status().isOk());
	}

	@Test
	void rejectsAnswerOfWrongKind() throws Exception {
		String typed = typedSession();
		answer(JsonPath.read(typed, "$.id"), JsonPath.read(typed, "$.questions[0].id"),
				"{\"optionId\": 1, \"responseMs\": 1}").andExpect(status().isBadRequest());
		answer(JsonPath.read(typed, "$.id"), JsonPath.read(typed, "$.questions[0].id"),
				"{\"text\": \"%s\", \"responseMs\": 1}".formatted("a".repeat(201))).andExpect(status().isBadRequest());
		String choice = created("{\"exerciseTypes\": [\"KANA_TO_ROMAJI\"], \"questionCount\": 5}");
		assertThat(JsonPath.<List<String>>read(choice, "$.questions[*].answerMode")).containsOnly("CHOICE");
		answer(JsonPath.read(choice, "$.id"), JsonPath.read(choice, "$.questions[0].id"),
				"{\"text\": \"a\", \"responseMs\": 1}").andExpect(status().isBadRequest());
	}

	@Test
	void namesAreSeparateExerciseWithTypedAnswers() throws Exception {
		int bleach = jdbc.sql("SELECT id FROM anime_series WHERE name = 'Bleach'").query(Integer.class).single();
		String body = "{\"exerciseTypes\": [\"NAME_TO_ROMAJI_TYPED\"], \"questionCount\": 100, \"seriesIds\": [%d]}"
				.formatted(bleach);
		create(body).andExpect(status().isUnprocessableContent()); // znaki jeszcze nieopanowane
		learnAllKana();
		String json = created(body);
		Object session = JsonPath.read(json, "$.id");
		assertThat(JsonPath.<List<String>>read(json, "$.questions[*].answerMode")).hasSize(count("anime_character WHERE series_id = " + bleach))
				.containsOnly("TEXT");
		assertThat(json).doesNotContain("imagePath", ".png"); // nazwa pliku zdradzałaby odpowiedź

		typed(session, json, "くろさき いちご", "kurosaki ichigo").andExpect(jsonPath("$.correct").value(true))
				.andExpect(jsonPath("$.feedback.romaji").value("Kurosaki Ichigo"))
				.andExpect(jsonPath("$.feedback.romajiKunrei").value("Kurosaki Itigo"))
				.andExpect(jsonPath("$.feedback.series").value("Bleach"))
				.andExpect(jsonPath("$.feedback.imagePath").value("bleach/kurosaki-ichigo.png"))
				.andExpect(jsonPath("$.feedback.translations").doesNotExist());
		typed(session, json, "くちき るきあ", "rukia kuchiki").andExpect(jsonPath("$.correct").value(false));
		mvc.perform(post("/api/sessions/{id}/finish", session)).andExpect(status().isOk())
				.andExpect(jsonPath("$.mistakes[0].chosenLabel").value("rukia kuchiki"))
				.andExpect(jsonPath("$.mistakes[0].correctLabel").value("Kuchiki Rukia"));
	}

	@Test
	void namesDoNotMixWithOtherExercises() throws Exception {
		String words = typedSession();
		assertThat(JsonPath.<List<String>>read(words, "$.questions[*].prompt")).doesNotContain("くろさき いちご");
		String both = created("""
				{"exerciseTypes": ["WORD_TO_ROMAJI_TYPED", "NAME_TO_ROMAJI_TYPED"], "questionCount": 10,
				 "includeLockedWords": true}""");
		List<String> types = JsonPath.read(both, "$.questions[*].exerciseType");
		assertThat(types).filteredOn("NAME_TO_ROMAJI_TYPED"::equals).hasSize(5);
	}

	@Test
	void readsSessionSavedBeforeCharactersWereAdded() throws Exception {
		Object id = JsonPath.read(created("{\"exerciseTypes\": [\"KANA_TO_ROMAJI\"], \"questionCount\": 5}"), "$.id");
		jdbc.sql("UPDATE quiz_session SET config = config - 'seriesIds'").update();
		mvc.perform(get("/api/sessions/{id}", id)).andExpect(status().isOk());
	}

}
