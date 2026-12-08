package com.nebras.exam;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "exams")
public class Exam {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "classroom_id")
    private Long classroomId;

    private String title;

    @Column(name = "opens_at")
    private OffsetDateTime opensAt;

    @Column(name = "closes_at")
    private OffsetDateTime closesAt;

    @Column(name = "duration_min")
    private Integer durationMin;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getClassroomId() { return classroomId; }
    public void setClassroomId(Long classroomId) { this.classroomId = classroomId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public OffsetDateTime getOpensAt() { return opensAt; }
    public void setOpensAt(OffsetDateTime opensAt) { this.opensAt = opensAt; }
    public OffsetDateTime getClosesAt() { return closesAt; }
    public void setClosesAt(OffsetDateTime closesAt) { this.closesAt = closesAt; }
    public Integer getDurationMin() { return durationMin; }
    public void setDurationMin(Integer durationMin) { this.durationMin = durationMin; }
}
