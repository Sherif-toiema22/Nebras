package com.nebras.rating;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.nebras.support.IntegrationTest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RatingTest extends IntegrationTest {

    private Map<String, Object> entry(long studentId, int commitment, int participation, int homework, int behavior, String note) {
        return Map.of("studentId", studentId, "commitment", commitment, "participation", participation,
                "homework", homework, "behavior", behavior, "note", note);
    }

    private Map<String, Object> request(Fixture f, String month, Map<String, Object> entry) {
        return Map.of("classroomId", f.classroomId(), "month", month, "entries", List.of(entry));
    }

    @Test
    void teacherSavesAndThenReadsTheRatingSheet() throws Exception {
        Fixture f = createFixture();

        JsonNode before = read(getAs(f.teacherToken(), "/api/classrooms/" + f.classroomId() + "/ratings?month=2026-11")
                .andExpect(status().isOk()));
        assertThat(before).hasSize(1);
        assertThat(before.get(0).get("commitment").isNull()).isTrue();

        assertThat(read(putJson(f.teacherToken(), "/api/ratings",
                request(f, "2026-11", entry(f.student().id(), 4, 5, 3, 4, "good")))
                .andExpect(status().isOk())).get("saved").asInt()).isEqualTo(1);

        JsonNode after = read(getAs(f.teacherToken(), "/api/classrooms/" + f.classroomId() + "/ratings?month=2026-11"));
        assertThat(after.get(0).get("commitment").asInt()).isEqualTo(4);
        assertThat(after.get(0).get("note").asText()).isEqualTo("good");
    }

    @Test
    void savingTwiceUpdatesInsteadOfDuplicating() throws Exception {
        Fixture f = createFixture();
        putJson(f.teacherToken(), "/api/ratings", request(f, "2026-11", entry(f.student().id(), 3, 3, 3, 3, ""))).andExpect(status().isOk());
        putJson(f.teacherToken(), "/api/ratings", request(f, "2026-11", entry(f.student().id(), 5, 5, 5, 5, ""))).andExpect(status().isOk());

        JsonNode history = read(getAs(f.parentToken(), "/api/students/" + f.student().id() + "/ratings").andExpect(status().isOk()));
        assertThat(history).hasSize(1);
        assertThat(history.get(0).get("commitment").asInt()).isEqualTo(5);
    }

    @Test
    void parentSeesTheAverageAndMonthsNewestFirst() throws Exception {
        Fixture f = createFixture();
        putJson(f.teacherToken(), "/api/ratings", request(f, "2026-10", entry(f.student().id(), 4, 5, 3, 4, ""))).andExpect(status().isOk());
        putJson(f.teacherToken(), "/api/ratings", request(f, "2026-11", entry(f.student().id(), 5, 5, 5, 4, ""))).andExpect(status().isOk());

        JsonNode history = read(getAs(f.parentToken(), "/api/students/" + f.student().id() + "/ratings"));
        assertThat(history).hasSize(2);
        assertThat(history.get(0).get("month").asText()).isEqualTo("2026-11-01");
        assertThat(history.get(0).get("average").asDouble()).isEqualTo(4.8);
        assertThat(history.get(1).get("average").asDouble()).isEqualTo(4.0);
    }

    @Test
    void valueOutsideOneToFiveIs400() throws Exception {
        Fixture f = createFixture();
        putJson(f.teacherToken(), "/api/ratings", request(f, "2026-11", entry(f.student().id(), 6, 3, 3, 3, ""))).andExpect(status().isBadRequest());
        putJson(f.teacherToken(), "/api/ratings", request(f, "2026-11", entry(f.student().id(), 0, 3, 3, 3, ""))).andExpect(status().isBadRequest());
    }

    @Test
    void invalidMonthIs400() throws Exception {
        Fixture f = createFixture();
        getAs(f.teacherToken(), "/api/classrooms/" + f.classroomId() + "/ratings?month=2026-13").andExpect(status().isBadRequest());
        putJson(f.teacherToken(), "/api/ratings", request(f, "november", entry(f.student().id(), 3, 3, 3, 3, ""))).andExpect(status().isBadRequest());
    }

    @Test
    void otherTeacherCannotRateOrReadTheSheet() throws Exception {
        Fixture f = createFixture();
        putJson(f.otherTeacherToken(), "/api/ratings", request(f, "2026-11", entry(f.student().id(), 3, 3, 3, 3, ""))).andExpect(status().isForbidden());
        getAs(f.otherTeacherToken(), "/api/classrooms/" + f.classroomId() + "/ratings?month=2026-11").andExpect(status().isForbidden());
    }

    @Test
    void studentOutsideTheClassroomIs400() throws Exception {
        Fixture f = createFixture();
        putJson(f.teacherToken(), "/api/ratings", request(f, "2026-11", entry(f.otherStudent().id(), 3, 3, 3, 3, ""))).andExpect(status().isBadRequest());
    }

    @Test
    void studentsAndParentsCannotRate() throws Exception {
        Fixture f = createFixture();
        putJson(f.studentToken(), "/api/ratings", request(f, "2026-11", entry(f.student().id(), 5, 5, 5, 5, ""))).andExpect(status().isForbidden());
        putJson(f.parentToken(), "/api/ratings", request(f, "2026-11", entry(f.student().id(), 5, 5, 5, 5, ""))).andExpect(status().isForbidden());
    }

    @Test
    void ratingHistoryIsVisibleOnlyToThoseWhoMaySeeTheStudent() throws Exception {
        Fixture f = createFixture();
        getAs(f.parentToken(), "/api/students/" + f.otherStudent().id() + "/ratings").andExpect(status().isForbidden());
        getAs(f.studentToken(), "/api/students/" + f.otherStudent().id() + "/ratings").andExpect(status().isForbidden());
        getAs(f.otherTeacherToken(), "/api/students/" + f.student().id() + "/ratings").andExpect(status().isForbidden());
        mvc.perform(get("/api/students/" + f.student().id() + "/ratings")).andExpect(status().isUnauthorized());
    }
}
