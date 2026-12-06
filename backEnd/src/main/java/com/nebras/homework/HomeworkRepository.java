package com.nebras.homework;

import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HomeworkRepository extends JpaRepository<Homework, Long> {
    List<Homework> findByClassroomIdOrderByDueAtDesc(Long classroomId);
    List<Homework> findTop50ByClassroomIdOrderByDueAtDesc(Long classroomId);
    List<Homework> findByClassroomIdAndDueAtGreaterThanEqualAndDueAtLessThan(Long classroomId, OffsetDateTime from, OffsetDateTime to);
}
