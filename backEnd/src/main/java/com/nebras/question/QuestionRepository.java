package com.nebras.question;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuestionRepository extends JpaRepository<Question, Long> {
    List<Question> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);

    /** أيّ من هذه الأسئلة مستخدم في اختبار؟ (جدول exam_questions ينشئه ملف V1). */
    @Query(value = "select distinct question_id from exam_questions where question_id in (:ids)", nativeQuery = true)
    List<Long> usedAmong(@Param("ids") Collection<Long> ids);
}
