package com.nebras.exam;

import jakarta.persistence.*;

/** سؤال داخل امتحان، بترتيبه. */
@Entity
@Table(name = "exam_questions")
@IdClass(ExamQuestionId.class)
public class ExamQuestion {
    @Id @Column(name = "exam_id")
    private Long examId;

    @Id @Column(name = "question_id")
    private Long questionId;

    private Integer position;

    public Long getExamId() { return examId; }
    public void setExamId(Long examId) { this.examId = examId; }
    public Long getQuestionId() { return questionId; }
    public void setQuestionId(Long questionId) { this.questionId = questionId; }
    public Integer getPosition() { return position; }
    public void setPosition(Integer position) { this.position = position; }
}
