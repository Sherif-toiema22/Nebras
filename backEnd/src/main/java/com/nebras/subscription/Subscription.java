package com.nebras.subscription;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/** اشتراك طالب عن شهر. المبلغ يُثبَّت وقت إنشاء الصف، فتغيّر الأسعار لا يمسّ ما سُجّل. */
@Entity
@Table(name = "subscriptions")
public class Subscription {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id")
    private Long studentId;

    /** أول يوم في الشهر (العمود month في الجدول). */
    @Column(name = "month")
    private LocalDate subscriptionMonth;

    private BigDecimal amount;

    private boolean paid;

    @Column(name = "paid_at")
    private OffsetDateTime paidAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public LocalDate getSubscriptionMonth() { return subscriptionMonth; }
    public void setSubscriptionMonth(LocalDate subscriptionMonth) { this.subscriptionMonth = subscriptionMonth; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public boolean isPaid() { return paid; }
    public void setPaid(boolean paid) { this.paid = paid; }
    public OffsetDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(OffsetDateTime paidAt) { this.paidAt = paidAt; }
}
