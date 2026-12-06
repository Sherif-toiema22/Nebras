package com.nebras.homework;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

/** تذكير أُرسل لولي أمر طالب عن واجب (مرة واحدة فقط). */
@Entity
@Table(name = "homework_reminders")
@IdClass(HomeworkReminderId.class)
public class HomeworkReminder {
    @Id @Column(name = "homework_id")
    private Long homeworkId;

    @Id @Column(name = "student_id")
    private Long studentId;

    @Column(name = "sent_at", insertable = false, updatable = false)
    private OffsetDateTime sentAt;

    public Long getHomeworkId() { return homeworkId; }
    public void setHomeworkId(Long homeworkId) { this.homeworkId = homeworkId; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public OffsetDateTime getSentAt() { return sentAt; }
    public void setSentAt(OffsetDateTime sentAt) { this.sentAt = sentAt; }
}
