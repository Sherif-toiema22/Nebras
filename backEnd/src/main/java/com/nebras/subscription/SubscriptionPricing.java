package com.nebras.subscription;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * مبلغ اشتراك الطالب الشهري: الرسم الأساسي، وخصم نسبة مئوية لمن له إخوة
 * (طلاب نشطون يشتركون معه في ولي أمر). الناتج بجنيهين عشريين دائمًا.
 */
public final class SubscriptionPricing {
    private SubscriptionPricing() {}

    public static BigDecimal amount(BigDecimal fee, int discountPercent, boolean hasSibling) {
        if (discountPercent < 0 || discountPercent > 100)
            throw new IllegalArgumentException("discountPercent must be between 0 and 100");
        BigDecimal base = fee.setScale(2, RoundingMode.HALF_UP);
        if (!hasSibling || discountPercent == 0) return base;
        BigDecimal factor = BigDecimal.valueOf(100 - discountPercent).divide(BigDecimal.valueOf(100));
        return base.multiply(factor).setScale(2, RoundingMode.HALF_UP);
    }
}
