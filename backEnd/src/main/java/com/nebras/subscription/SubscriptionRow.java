package com.nebras.subscription;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/** نتيجة استعلام الكشف: القيم فارغة لمن لا صف اشتراك له في الشهر. */
public record SubscriptionRow(Long studentId, String fullName, BigDecimal amount, Boolean paid, OffsetDateTime paidAt) {}
