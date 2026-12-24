package com.xzymon.hiccup.progress.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.xzymon.hiccup.common.ExerciseType;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Statystyki liczone wprost z historii odpowiedzi ({@code question}). */
@Repository
@RequiredArgsConstructor
public class AnswerStatsRepository {

	/** Pomyłka: o co pytano i co wybrano; zależnie od typu ćwiczenia wypełnione są inne pola. */
	public record ConfusionRow(ExerciseType exerciseType, Integer kanaId, Integer wordId, Integer characterId,
			Integer chosenKanaId, Integer chosenWordId, String chosenText, int count, Instant lastAt) {
	}

	public record AnswerTotals(long total, long recent, long recentCorrect) {
	}

	private final JdbcClient jdbc;

	/** Najczęstsze pomyłki; pominięte pytania się nie liczą. */
	public List<ConfusionRow> findConfusions(int userId, List<ExerciseType> types, Instant since, int limit) {
		return jdbc.sql("""
				SELECT q.exercise_type, q.kana_id, q.word_id, q.character_id, o.option_kana_id, o.option_word_id,
				       coalesce(o.option_text, q.answer_text) AS chosen_text,
				       count(*) AS cnt, max(q.answered_at) AS last_at
				FROM question q
				LEFT JOIN question_option o ON o.id = q.chosen_option_id
				WHERE q.user_id = :userId AND NOT q.is_correct
				  AND (q.chosen_option_id IS NOT NULL OR q.answer_text IS NOT NULL)
				  AND q.exercise_type::text IN (:types)
				  AND q.answered_at >= :since
				GROUP BY 1, 2, 3, 4, 5, 6, 7
				ORDER BY cnt DESC, last_at DESC
				LIMIT :limit
				""")
				.param("userId", userId)
				.param("types", types.stream().map(Enum::name).toList())
				.param("since", Timestamp.from(since))
				.param("limit", limit)
				.query((rs, _) -> new ConfusionRow(
						ExerciseType.valueOf(rs.getString("exercise_type")),
						rs.getObject("kana_id", Integer.class),
						rs.getObject("word_id", Integer.class),
						rs.getObject("character_id", Integer.class),
						rs.getObject("option_kana_id", Integer.class),
						rs.getObject("option_word_id", Integer.class),
						rs.getString("chosen_text"),
						rs.getInt("cnt"),
						rs.getTimestamp("last_at").toInstant()))
				.list();
	}

	/** Z czym mylone są znaki: id znaku → (id wybranego znaku → ile razy). */
	public Map<Integer, Map<Integer, Integer>> findKanaConfusions(int userId) {
		record Row(int kanaId, int chosenId, int count) {
		}
		return jdbc.sql("""
				SELECT q.kana_id, o.option_kana_id AS chosen_id, count(*) AS count
				FROM question q
				JOIN question_option o ON o.id = q.chosen_option_id
				WHERE q.user_id = :userId AND NOT q.is_correct AND q.kana_id IS NOT NULL
				GROUP BY 1, 2
				""")
				.param("userId", userId)
				.query((rs, _) -> new Row(rs.getInt("kana_id"), rs.getInt("chosen_id"), rs.getInt("count")))
				.stream()
				.collect(Collectors.groupingBy(Row::kanaId, Collectors.toMap(Row::chosenId, Row::count)));
	}

	public AnswerTotals countAnswers(int userId, Instant recentSince) {
		return jdbc.sql("""
				SELECT count(*) AS total,
				       count(*) FILTER (WHERE answered_at >= :since) AS recent,
				       count(*) FILTER (WHERE answered_at >= :since AND is_correct) AS recent_correct
				FROM question
				WHERE user_id = :userId AND answered_at IS NOT NULL
				""")
				.param("userId", userId)
				.param("since", Timestamp.from(recentSince))
				.query((rs, _) -> new AnswerTotals(rs.getLong("total"), rs.getLong("recent"),
						rs.getLong("recent_correct")))
				.single();
	}

	/** Dni (w podanej strefie), w których była sesja, od najnowszego. */
	public List<LocalDate> findSessionDays(int userId, ZoneId zone) {
		return jdbc.sql("""
				SELECT DISTINCT (started_at AT TIME ZONE :zone)::date AS day
				FROM quiz_session
				WHERE user_id = :userId
				ORDER BY day DESC
				""")
				.param("userId", userId)
				.param("zone", zone.getId())
				.query((rs, _) -> rs.getObject("day", LocalDate.class))
				.list();
	}

}
