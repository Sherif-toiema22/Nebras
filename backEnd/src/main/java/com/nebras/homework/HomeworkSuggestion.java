package com.nebras.homework;

/**
 * اقتراح نجوم معيار "الواجب" في التقييم الشهري من نسبة التسليم.
 * اقتراح فقط: المعلم يقبله أو يغيّره. لا واجبات في الشهر = لا اقتراح (null).
 * 100% = 5، من 80% = 4، من 60% = 3، من 40% = 2، أقل = 1.
 */
public final class HomeworkSuggestion {
    private HomeworkSuggestion() {}

    public static Integer stars(int submitted, int total) {
        if (total <= 0) return null;
        int percent = submitted * 100 / total;
        if (percent >= 100) return 5;
        if (percent >= 80) return 4;
        if (percent >= 60) return 3;
        if (percent >= 40) return 2;
        return 1;
    }
}
