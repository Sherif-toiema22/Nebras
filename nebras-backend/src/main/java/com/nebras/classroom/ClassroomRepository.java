package com.nebras.classroom;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClassroomRepository extends JpaRepository<Classroom, Long> {
    boolean existsByIdAndTeacherId(Long id, Long teacherId);
    List<Classroom> findAllByOrderByNameAsc();
    List<Classroom> findByTeacherIdOrderByNameAsc(Long teacherId);
}
