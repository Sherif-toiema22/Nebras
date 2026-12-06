package com.nebras.subscription;

import com.nebras.classroom.ParentLinkRepository;
import com.nebras.classroom.StudentRepository;
import com.nebras.rating.RatingService;
import com.nebras.security.Access;
import com.nebras.security.AuthUser;
import com.nebras.subscription.SubscriptionDtos.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SubscriptionService {
    private final SubscriptionRepository subscriptions;
    private final StudentRepository students;
    private final ParentLinkRepository links;
    private final Access access;
    private final BigDecimal fee;
    private final int discountPercent;

    public SubscriptionService(SubscriptionRepository subscriptions, StudentRepository students,
                               ParentLinkRepository links, Access access,
                               @Value("${nebras.subscription.monthly-fee:200}") BigDecimal fee,
                               @Value("${nebras.subscription.sibling-discount-percent:25}") int discountPercent) {
        if (discountPercent < 0 || discountPercent > 100)
            throw new IllegalStateException("nebras.subscription.sibling-discount-percent must be between 0 and 100");
        this.subscriptions = subscriptions; this.students = students; this.links = links; this.access = access;
        this.fee = fee.setScale(2, java.math.RoundingMode.HALF_UP);
        this.discountPercent = discountPercent;
    }

    /** المبلغ المتوقع الآن لطالب لم يُسجَّل له صف في الشهر. */
    private BigDecimal expected(long studentId) {
        return SubscriptionPricing.amount(fee, discountPercent, links.countActiveSiblings(studentId) > 0);
    }

    private boolean discounted(BigDecimal amount) {
        return amount.compareTo(fee) < 0;
    }

    @Transactional(readOnly = true)
    public Sheet sheet(AuthUser u, long classroomId, String month) {
        if (!access.teachesClassroom(u, classroomId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        LocalDate start = RatingService.monthStart(month);
        OffsetDateTime end = start.plusMonths(1).atStartOfDay().atOffset(ZoneOffset.UTC);

        List<Row> rows = subscriptions.classroomSheet(classroomId, start, end).stream().map(r -> {
            BigDecimal amount = r.amount() != null ? r.amount() : expected(r.studentId());
            return new Row(r.studentId(), r.fullName(), amount, Boolean.TRUE.equals(r.paid()), r.paidAt(), discounted(amount));
        }).toList();

        BigDecimal expectedTotal = rows.stream().map(Row::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal paidTotal = rows.stream().filter(Row::paid).map(Row::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        int paidCount = (int) rows.stream().filter(Row::paid).count();
        return new Sheet(month, fee, discountPercent, rows, expectedTotal, paidTotal, paidCount, rows.size() - paidCount);
    }

    /** تسجيل دفع أو إلغاؤه. أول تسجيل لطالب في شهر يُثبّت مبلغه (بخصم الإخوة إن وُجد). */
    @Transactional
    public SaveResult save(AuthUser u, SaveRequest r) {
        if (!access.teachesClassroom(u, r.classroomId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        LocalDate month = RatingService.monthStart(r.month());
        for (Entry e : r.entries()) {
            if (!students.existsByUserIdAndClassroomId(e.studentId(), r.classroomId()))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "الطالب " + e.studentId() + " ليس في هذا الفصل");
            Subscription s = subscriptions.findByStudentIdAndSubscriptionMonth(e.studentId(), month).orElseGet(() -> {
                Subscription created = new Subscription();
                created.setStudentId(e.studentId());
                created.setSubscriptionMonth(month);
                created.setAmount(expected(e.studentId()));
                return created;
            });
            boolean wasPaid = s.isPaid();
            s.setPaid(e.paid());
            if (e.paid() && !wasPaid) s.setPaidAt(OffsetDateTime.now(ZoneOffset.UTC));
            if (!e.paid()) s.setPaidAt(null);
            subscriptions.save(s);
        }
        return new SaveResult(r.entries().size());
    }

    @Transactional(readOnly = true)
    public StudentSubscription forStudent(AuthUser u, long studentId, String month) {
        if (!access.canViewStudent(u, studentId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (!students.existsById(studentId))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "الطالب غير مسجل في فصل");
        LocalDate start = RatingService.monthStart(month);
        return subscriptions.findByStudentIdAndSubscriptionMonth(studentId, start)
                .map(s -> new StudentSubscription(month, s.getAmount(), s.isPaid(), s.getPaidAt(), discounted(s.getAmount())))
                .orElseGet(() -> {
                    BigDecimal amount = expected(studentId);
                    return new StudentSubscription(month, amount, false, null, discounted(amount));
                });
    }
}
