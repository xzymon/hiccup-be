package com.xzymon.hiccup.progress.repository;

import java.util.List;
import java.util.Optional;

import com.xzymon.hiccup.common.ExerciseType;
import com.xzymon.hiccup.progress.domain.UserProgress;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface UserProgressRepository extends JpaRepository<UserProgress, Long> {

	List<UserProgress> findByUserId(int userId);

	/** Zakłada pusty wiersz; bezpieczne przy równoległych odpowiedziach (indeksy częściowe). */
	@Modifying
	@Query(value = """
			INSERT INTO user_progress (user_id, exercise_type, kana_id, word_id, character_id)
			VALUES (:userId, CAST(:exerciseType AS exercise_type), CAST(:kanaId AS smallint), CAST(:wordId AS int),
			        CAST(:characterId AS int))
			ON CONFLICT DO NOTHING
			""", nativeQuery = true)
	void insertIfAbsent(int userId, String exerciseType, Integer kanaId, Integer wordId, Integer characterId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<UserProgress> findByUserIdAndExerciseTypeAndKanaId(int userId, ExerciseType exerciseType, Integer kanaId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<UserProgress> findByUserIdAndExerciseTypeAndWordId(int userId, ExerciseType exerciseType, Integer wordId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<UserProgress> findByUserIdAndExerciseTypeAndCharacterId(int userId, ExerciseType exerciseType,
			Integer characterId);

}
