package com.nebras.subscription;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public final class SubscriptionDtos {
    private SubscriptionDtos() {}

    /** سطر في كشف اشتراكات الفصل. amount = المبلغ المثبَّت إن سُجّل، وإلا المبلغ المتوقع الآن. */
    public record Row(Long studentId, String fullName, BigDecimal amount, boolean paid,
                      OffsetDateTime paidAt, boolean siblingDiscount) {}

    public record Sheet(String month, BigDecimal fee, int discountPercent, List<Row> rows,
                        BigDecimal expectedTotal, BigDecimal paidTotal, int paidCount, int unpaidCount) {}

    public record Entry(@NotNull Long studentId, @NotNull Boolean paid) {}

    public record SaveRequest(@NotNull Long classroomId,
                              @NotNull @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])") String month,
                              @NotEmpty List<@Valid Entry> entries) {}

    public record SaveResult(int saved) {}

    /** ما يراه الطالب وولي أمره عن اشتراك شهر. */
    public record StudentSubscription(String month, BigDecimal amount, boolean paid, OffsetDateTime paidAt,
                                      boolean siblingDiscount) {}
}
