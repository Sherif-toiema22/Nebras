package com.nebras.ranking;

import com.nebras.rating.RatingRow;
import com.nebras.ranking.RankingDtos.RankedStudent;
import java.util.Comparator;
import java.util.List;
import java.util.ArrayList;

/**
 * ترتيب أوائل الشهر من تقييم المعلم فقط (لا حضور).
 * الدرجة = مجموع المعايير الأربعة × 5 (من 20 إلى 100).
 * كسر التعادل: الأعلى في السلوك، ثم الأعلى في الالتزام.
 * من تتطابق (الدرجة والسلوك والالتزام) عندهم يتشاركون المركز نفسه (1، 1، 3...)،
 * فلا نُفرّق بين طالبين متساويين فعلًا بسبب ترتيب الاسم.
 * من لم تكتمل معاييره الأربعة لا يدخل الترتيب.
 */
public final class RankingCalculator {
    private RankingCalculator() {}

    public static boolean complete(RatingRow r) {
        return r.commitment() != null && r.participation() != null && r.homework() != null && r.behavior() != null;
    }

    private static int total(RatingRow r) {
        return r.commitment() + r.participation() + r.homework() + r.behavior();
    }

    private static boolean sameStanding(RatingRow a, RatingRow b) {
        return total(a) == total(b) && a.behavior().equals(b.behavior()) && a.commitment().equals(b.commitment());
    }

    public static List<RankedStudent> rank(List<RatingRow> rows) {
        List<RatingRow> sorted = new ArrayList<>(rows.stream().filter(RankingCalculator::complete).toList());
        sorted.sort(Comparator
                .comparingInt(RankingCalculator::total).reversed()
                .thenComparing(Comparator.comparingInt((RatingRow r) -> r.behavior()).reversed())
                .thenComparing(Comparator.comparingInt((RatingRow r) -> r.commitment()).reversed())
                .thenComparing(RatingRow::fullName));

        List<RankedStudent> result = new ArrayList<>();
        int rank = 0;
        for (int i = 0; i < sorted.size(); i++) {
            RatingRow r = sorted.get(i);
            if (i == 0 || !sameStanding(sorted.get(i - 1), r)) rank = i + 1;
            result.add(new RankedStudent(rank, r.studentId(), r.fullName(), total(r) * 5,
                    r.commitment(), r.participation(), r.homework(), r.behavior()));
        }
        return result;
    }
}
