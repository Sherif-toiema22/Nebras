package com.nebras.exam;

import java.math.BigDecimal;

/** تصحيح سؤال اختيار من متعدد: الدرجة كاملة إن كان الاختيار الصحيح، وإلا صفر. */
public final class ExamScoring {
    private ExamScoring() {}

    public static BigDecimal questionScore(BigDecimal maxScore, Long chosenOptionId, Long correctOptionId) {
        if (chosenOptionId == null || correctOptionId == null) return BigDecimal.ZERO;
        return chosenOptionId.equals(correctOptionId) ? maxScore : BigDecimal.ZERO;
    }
}
