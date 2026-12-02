package com.nebras.rating;

import jakarta.persistence.*;
import java.time.LocalDate;

/** تقييم المعلم لطالب في شهر: أربعة معايير من 1 إلى 5. تقييم واحد لكل طالب في الشهر. */
@Entity
@Table(name = "ratings")
public class Rating {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id")
    private Long studentId;

    @Column(name = "teacher_id")
    private Long teacherId;

    /** أول يوم في الشهر (العمود month في الجدول). */
    @Column(name = "month")
    private LocalDate ratingMonth;

    private Integer commitment;
    private Integer participation;
    private Integer homework;
    private Integer behavior;
    private String note;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public Long getTeacherId() { return teacherId; }
    public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }
    public LocalDate getRatingMonth() { return ratingMonth; }
    public void setRatingMonth(LocalDate ratingMonth) { this.ratingMonth = ratingMonth; }
    public Integer getCommitment() { return commitment; }
    public void setCommitment(Integer commitment) { this.commitment = commitment; }
    public Integer getParticipation() { return participation; }
    public void setParticipation(Integer participation) { this.participation = participation; }
    public Integer getHomework() { return homework; }
    public void setHomework(Integer homework) { this.homework = homework; }
    public Integer getBehavior() { return behavior; }
    public void setBehavior(Integer behavior) { this.behavior = behavior; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
