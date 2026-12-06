package com.nebras.homework;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

/** حالة طالب في واجب. لا صف = لم يُسلَّم. */
@Entity
@Table(name = "homework_submissions")
public class HomeworkSubmission {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "homework_id")
    private Long homeworkId;

    @Column(name = "student_id")
    private Long studentId;

    @Column(name = "file_path")
    private String filePath;

    @Column(name = "submitted_at", insertable = false, updatable = false)
    private OffsetDateTime submittedAt;

    @Enumerated(EnumType.STRING)
    private HomeworkStatus status;

    @Enumerated(EnumType.STRING)
    private HomeworkGrade grade;

    private String feedback;

    @Column(name = "graded_at")
    private OffsetDateTime gradedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getHomeworkId() { return homeworkId; }
    public void setHomeworkId(Long homeworkId) { this.homeworkId = homeworkId; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    public OffsetDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(OffsetDateTime submittedAt) { this.submittedAt = submittedAt; }
    public HomeworkStatus getStatus() { return status; }
    public void setStatus(HomeworkStatus status) { this.status = status; }
    public HomeworkGrade getGrade() { return grade; }
    public void setGrade(HomeworkGrade grade) { this.grade = grade; }
    public String getFeedback() { return feedback; }
    public void setFeedback(String feedback) { this.feedback = feedback; }
    public OffsetDateTime getGradedAt() { return gradedAt; }
    public void setGradedAt(OffsetDateTime gradedAt) { this.gradedAt = gradedAt; }
}
