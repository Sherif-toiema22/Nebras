package com.nebras.subscription;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class SubscriptionPricingTest {
    private static BigDecimal d(String s) { return new BigDecimal(s); }

    @Test
    void fullFeeWithoutSiblings() {
        assertThat(SubscriptionPricing.amount(d("200"), 25, false)).isEqualByComparingTo("200.00");
    }

    @Test
    void discountedFeeWithSiblings() {
        assertThat(SubscriptionPricing.amount(d("200"), 25, true)).isEqualByComparingTo("150.00");
    }

    @Test
    void zeroDiscountKeepsTheFee() {
        assertThat(SubscriptionPricing.amount(d("200"), 0, true)).isEqualByComparingTo("200.00");
    }

    @Test
    void resultAlwaysHasTwoDecimals() {
        assertThat(SubscriptionPricing.amount(d("199"), 25, true).toPlainString()).isEqualTo("149.25");
        assertThat(SubscriptionPricing.amount(d("100.50"), 33, true).toPlainString()).isEqualTo("67.34");
    }

    @Test
    void invalidDiscountIsRejected() {
        assertThatThrownBy(() -> SubscriptionPricing.amount(d("200"), 101, true)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SubscriptionPricing.amount(d("200"), -1, true)).isInstanceOf(IllegalArgumentException.class);
    }
}
