package com.nebras.exam;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExamQuestionRepository extends JpaRepository<ExamQuestion, ExamQuestionId> {
    List<ExamQuestion> findByExamIdOrderByPositionAsc(Long examId);
    void deleteByExamId(Long examId);
}
