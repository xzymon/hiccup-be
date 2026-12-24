package com.xzymon.hiccup;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

/** Cała aplikacja na PostgreSQL z Testcontainers; każdy test zaczyna bez historii użytkownika. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(IntegrationTest.PostgresConfig.class)
public abstract class IntegrationTest {

	@TestConfiguration(proxyBeanMethods = false)
	static class PostgresConfig {

		@Bean
		@ServiceConnection
		PostgreSQLContainer postgres() {
			return new PostgreSQLContainer("postgres:18-alpine");
		}

	}

	@Autowired
	protected MockMvc mvc;

	@Autowired
	protected JdbcClient jdbc;

	@BeforeEach
	void clearHistory() {
		jdbc.sql("TRUNCATE app_user RESTART IDENTITY CASCADE").update();
	}

	/** Liczby elementów słownika bierzemy z bazy, żeby nowa paczka danych nie psuła testów. */
	protected int count(String fromClause) {
		return jdbc.sql("SELECT count(*) FROM " + fromClause).query(Integer.class).single();
	}

	/** Zaległe powtórki idą do sesji pierwsze, więc te słowa trafią do niej przy każdej wielkości słownika. */
	protected void makeWordsDue(String exerciseType, String... kana) {
		jdbc.sql("INSERT INTO app_user (username) VALUES ('me') ON CONFLICT DO NOTHING").update();
		int inserted = jdbc.sql("""
				INSERT INTO user_progress (user_id, exercise_type, word_id, attempts, correct, next_due_at)
				SELECT u.id, CAST(:type AS exercise_type), w.id, 1, 1, now() - interval '1 day'
				FROM app_user u CROSS JOIN word w WHERE w.kana IN (:kana)
				""").param("type", exerciseType).param("kana", List.of(kana)).update();
		assertThat(inserted).isEqualTo(kana.length);
	}

	/** Oznacza wszystkie znaki jako opanowane, co odblokowuje wszystkie słowa. */
	protected void learnAllKana() {
		jdbc.sql("INSERT INTO app_user (username) VALUES ('me') ON CONFLICT DO NOTHING").update();
		jdbc.sql("""
				INSERT INTO user_progress (user_id, exercise_type, kana_id, attempts, correct, current_streak,
				                           leitner_box, avg_response_ms, last_seen_at, next_due_at)
				SELECT u.id, 'KANA_TO_ROMAJI', k.id, 2, 2, 2, 2, 1000, now(), now() + interval '3 days'
				FROM app_user u CROSS JOIN kana k
				""").update();
	}

}
