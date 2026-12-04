package com.nebras.ranking;

import java.util.List;

public final class RankingDtos {
    private RankingDtos() {}

    /** طالب مُرتَّب. الدرجة من 100 = مجموع المعايير الأربعة × 5. */
    public record RankedStudent(int rank, long studentId, String fullName, int score,
                                int commitment, int participation, int homework, int behavior) {}

    public record Unrated(long studentId, String fullName) {}

    /** ما يراه المعلم: الترتيب الكامل ومن لم يُقيَّم بعد. */
    public record ClassroomTop(String month, List<RankedStudent> ranked, List<Unrated> unrated) {}

    public record PodiumEntry(int rank, String fullName, int score) {}

    public record MyPlace(int rank, int score) {}

    /** ما يراه الطالب وولي أمره: أول 3 فقط، وترتيب الطالب نفسه. */
    public record StudentTop(String month, List<PodiumEntry> podium, MyPlace me, int rankedCount) {}
}
