package com.nebras.homework;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HomeworkSubmissionRepository extends JpaRepository<HomeworkSubmission, Long> {
    List<HomeworkSubmission> findByHomeworkId(Long homeworkId);
    Optional<HomeworkSubmission> findByHomeworkIdAndStudentId(Long homeworkId, Long studentId);
    List<HomeworkSubmission> findByStudentIdAndHomeworkIdIn(Long studentId, Collection<Long> homeworkIds);
    List<HomeworkSubmission> findByHomeworkIdIn(Collection<Long> homeworkIds);
    long countByHomeworkIdAndStatusIn(Long homeworkId, Collection<HomeworkStatus> statuses);
    void deleteByHomeworkId(Long homeworkId);
}
