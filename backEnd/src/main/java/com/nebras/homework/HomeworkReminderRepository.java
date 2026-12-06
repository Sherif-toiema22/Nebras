package com.nebras.homework;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HomeworkReminderRepository extends JpaRepository<HomeworkReminder, HomeworkReminderId> {
    boolean existsByHomeworkIdAndStudentId(Long homeworkId, Long studentId);
    List<HomeworkReminder> findByHomeworkId(Long homeworkId);
    void deleteByHomeworkId(Long homeworkId);
}
