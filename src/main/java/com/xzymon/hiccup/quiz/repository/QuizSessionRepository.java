package com.xzymon.hiccup.quiz.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.xzymon.hiccup.quiz.domain.QuizSession;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface QuizSessionRepository extends JpaRepository<QuizSession, Long> {

	record SessionCounts(Long sessionId, long questions, long answered, long correct) {
	}

	Optional<QuizSession> findByIdAndUserId(Long id, int userId);

	/** Blokada wiersza sesji: odpowiedzi i zakończenie sesji wykonują się po kolei. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from QuizSession s where s.id = :id and s.userId = :userId")
	Optional<QuizSession> findForUpdate(Long id, int userId);

	Page<QuizSession> findByUserId(int userId, Pageable pageable);

	@Query("""
			select new com.xzymon.hiccup.quiz.repository.QuizSessionRepository$SessionCounts(
			    q.session.id, count(q), count(q.answeredAt), sum(case when q.correct = true then 1L else 0L end))
			from Question q
			where q.session.id in :sessionIds
			group by q.session.id
			""")
	List<SessionCounts> countQuestions(Collection<Long> sessionIds);

}
