package com.jobfinder.mock;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MockAnswerRepository extends JpaRepository<MockAnswer, Long> {
    List<MockAnswer> findBySessionIdOrderByQuestionOrderAsc(Long sessionId);
    Optional<MockAnswer> findBySessionIdAndQuestionId(Long sessionId, Long questionId);
}
