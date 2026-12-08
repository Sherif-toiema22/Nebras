package com.nebras.question;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuestionOptionRepository extends JpaRepository<QuestionOption, Long> {
    List<QuestionOption> findByQuestionIdOrderByIdAsc(Long questionId);
    List<QuestionOption> findByQuestionIdInOrderByIdAsc(Collection<Long> questionIds);
    void deleteByQuestionId(Long questionId);
}
