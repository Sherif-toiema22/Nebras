package com.nebras.subscription;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {
    Optional<Subscription> findByStudentIdAndSubscriptionMonth(Long studentId, LocalDate month);

    /**
     * طلاب الفصل النشطون الذين أُنشئ حسابهم قبل نهاية الشهر
     * (لا نُظهر طالبًا مدينًا بشهور سبقت انضمامه).
     */
    @Query("select new com.nebras.subscription.SubscriptionRow(s.userId, u.fullName, sub.amount, sub.paid, sub.paidAt) "
         + "from StudentProfile s join User u on u.id = s.userId "
         + "left join Subscription sub on sub.studentId = s.userId and sub.subscriptionMonth = :month "
         + "where s.classroomId = :cid and u.active = true and u.createdAt < :monthEnd order by u.fullName")
    List<SubscriptionRow> classroomSheet(@Param("cid") Long classroomId, @Param("month") LocalDate month,
                                         @Param("monthEnd") OffsetDateTime monthEnd);
}
