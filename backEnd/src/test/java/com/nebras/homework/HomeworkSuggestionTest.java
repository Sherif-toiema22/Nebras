package com.nebras.homework;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class HomeworkSuggestionTest {

    @Test
    void fullSubmissionGivesFiveStars() {
        assertThat(HomeworkSuggestion.stars(9, 9)).isEqualTo(5);
    }

    @Test
    void thresholdsAreEightySixtyAndFortyPercent() {
        assertThat(HomeworkSuggestion.stars(4, 5)).isEqualTo(4);
        assertThat(HomeworkSuggestion.stars(3, 5)).isEqualTo(3);
        assertThat(HomeworkSuggestion.stars(2, 5)).isEqualTo(2);
        assertThat(HomeworkSuggestion.stars(1, 5)).isEqualTo(1);
    }

    @Test
    void percentIsNotRoundedUp() {
        assertThat(HomeworkSuggestion.stars(59, 100)).isEqualTo(2);
    }

    @Test
    void noHomeworkMeansNoSuggestion() {
        assertThat(HomeworkSuggestion.stars(0, 0)).isNull();
    }
}
