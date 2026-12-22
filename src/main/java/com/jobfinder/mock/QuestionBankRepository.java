package com.jobfinder.mock;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuestionBankRepository extends JpaRepository<QuestionBank, Long> {
    List<QuestionBank> findBySkillIdInAndActiveTrue(Collection<Long> skillIds);
    List<QuestionBank> findByActiveTrue();
    List<QuestionBank> findAllByOrderByCreatedAtDesc();
    long countByActiveTrue();
}
