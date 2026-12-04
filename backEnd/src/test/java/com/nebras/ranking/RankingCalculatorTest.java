package com.nebras.ranking;

import static org.assertj.core.api.Assertions.assertThat;

import com.nebras.ranking.RankingDtos.RankedStudent;
import com.nebras.rating.RatingRow;
import java.util.List;
import org.junit.jupiter.api.Test;

class RankingCalculatorTest {

    private static RatingRow row(long id, String name, Integer c, Integer p, Integer h, Integer b) {
        return new RatingRow(id, name, c, p, h, b, null);
    }

    private static List<String> ranks(List<RankedStudent> list) {
        return list.stream().map(r -> r.fullName() + "=" + r.rank()).toList();
    }

    @Test
    void ordersByTotalThenBehavior() {
        var ranked = RankingCalculator.rank(List.of(
                row(1, "D", 3, 3, 3, 3), row(2, "C", 5, 5, 3, 3), row(3, "A", 5, 5, 5, 5), row(4, "B", 4, 4, 4, 4)));
        assertThat(ranks(ranked)).containsExactly("A=1", "B=2", "C=3", "D=4");
    }

    @Test
    void scoreIsTheTotalTimesFive() {
        var ranked = RankingCalculator.rank(List.of(row(1, "A", 5, 5, 5, 5), row(2, "B", 4, 4, 4, 4)));
        assertThat(ranked.get(0).score()).isEqualTo(100);
        assertThat(ranked.get(1).score()).isEqualTo(80);
    }

    @Test
    void whenTotalAndBehaviorAreEqualHigherCommitmentWins() {
        var ranked = RankingCalculator.rank(List.of(row(1, "X", 4, 5, 4, 4), row(2, "Y", 5, 4, 4, 4)));
        assertThat(ranks(ranked)).containsExactly("Y=1", "X=2");
    }

    @Test
    void exactTiesShareARankAndTheNextRankSkips() {
        var ranked = RankingCalculator.rank(List.of(row(1, "Zed", 4, 4, 4, 4), row(2, "Amr", 4, 4, 4, 4), row(3, "Low", 2, 2, 2, 2)));
        assertThat(ranks(ranked)).containsExactly("Amr=1", "Zed=1", "Low=3");
    }

    @Test
    void incompleteRatingsAreNotRanked() {
        var ranked = RankingCalculator.rank(List.of(row(1, "Full", 3, 3, 3, 3), row(2, "Part", 5, null, 5, 5), row(3, "None", null, null, null, null)));
        assertThat(ranks(ranked)).containsExactly("Full=1");
    }

    @Test
    void emptyInputGivesAnEmptyRanking() {
        assertThat(RankingCalculator.rank(List.of())).isEmpty();
    }
}
