package com.nebras.ranking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.nebras.support.IntegrationTest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RankingTest extends IntegrationTest {
    private static final String MONTH = "2026-11";

    private record Student(TestUser user, String token) {}

    private Student newStudent(Fixture f) throws Exception {
        TestUser user = createUser(f.adminToken(), "STUDENT");
        addStudent(f.adminToken(), f.classroomId(), user.id());
        return new Student(user, login(user.email(), PASSWORD));
    }

    private Map<String, Object> entry(long studentId, int c, int p, int h, int b) {
        return Map.of("studentId", studentId, "commitment", c, "participation", p, "homework", h, "behavior", b);
    }

    private void rate(Fixture f, Map<String, Object>... entries) throws Exception {
        putJson(f.teacherToken(), "/api/ratings",
                Map.of("classroomId", f.classroomId(), "month", MONTH, "entries", List.of(entries)))
                .andExpect(status().isOk());
    }

    private JsonNode top(Fixture f) throws Exception {
        return read(getAs(f.teacherToken(), "/api/classrooms/" + f.classroomId() + "/top?month=" + MONTH).andExpect(status().isOk()));
    }

    @SuppressWarnings("unchecked")
    @Test
    void teacherSeesTheFullRankingAndTheUnrated() throws Exception {
        Fixture f = createFixture();
        Student b = newStudent(f);
        Student c = newStudent(f);
        Student d = newStudent(f);
        // الطالب الأصلي في الفصل (f.student) يبقى بلا تقييم
        rate(f, entry(b.user().id(), 5, 5, 5, 5), entry(c.user().id(), 4, 4, 4, 4), entry(d.user().id(), 5, 5, 3, 3));

        JsonNode result = top(f);
        List<Long> order = new ArrayList<>();
        result.get("ranked").forEach(n -> order.add(n.get("studentId").asLong()));
        assertThat(order).containsExactly(b.user().id(), c.user().id(), d.user().id());
        assertThat(result.get("ranked").get(0).get("score").asInt()).isEqualTo(100);
        assertThat(result.get("unrated")).hasSize(1);
        assertThat(result.get("unrated").get(0).get("studentId").asLong()).isEqualTo(f.student().id());
    }

    @SuppressWarnings("unchecked")
    @Test
    void equalStudentsShareTheSameRank() throws Exception {
        Fixture f = createFixture();
        Student b = newStudent(f);
        rate(f, entry(f.student().id(), 4, 4, 4, 4), entry(b.user().id(), 4, 4, 4, 4));

        JsonNode ranked = top(f).get("ranked");
        assertThat(ranked.get(0).get("rank").asInt()).isEqualTo(1);
        assertThat(ranked.get(1).get("rank").asInt()).isEqualTo(1);
    }

    @SuppressWarnings("unchecked")
    @Test
    void studentSeesThePodiumAndOwnRankButNotTheFullList() throws Exception {
        Fixture f = createFixture();
        Student b = newStudent(f);
        Student c = newStudent(f);
        Student d = newStudent(f);
        // الطالب الأصلي أضعفهم فيحتل المركز الرابع
        rate(f, entry(b.user().id(), 5, 5, 5, 5), entry(c.user().id(), 4, 4, 4, 4),
                entry(d.user().id(), 3, 3, 3, 3), entry(f.student().id(), 2, 2, 2, 2));

        JsonNode mine = read(getAs(f.studentToken(), "/api/students/" + f.student().id() + "/top?month=" + MONTH).andExpect(status().isOk()));
        assertThat(mine.get("podium")).hasSize(3);
        assertThat(mine.get("me").get("rank").asInt()).isEqualTo(4);
        assertThat(mine.get("me").get("score").asInt()).isEqualTo(40);
        assertThat(mine.get("rankedCount").asInt()).isEqualTo(4);
        assertThat(mine.toString()).doesNotContain("studentId");

        // ولي الأمر يرى نفس ما يراه ابنه
        JsonNode viaParent = read(getAs(f.parentToken(), "/api/students/" + f.student().id() + "/top?month=" + MONTH).andExpect(status().isOk()));
        assertThat(viaParent.get("me").get("rank").asInt()).isEqualTo(4);
    }

    @Test
    void unratedStudentHasNoPlaceYet() throws Exception {
        Fixture f = createFixture();
        JsonNode mine = read(getAs(f.studentToken(), "/api/students/" + f.student().id() + "/top?month=" + MONTH).andExpect(status().isOk()));
        assertThat(mine.get("me").isNull()).isTrue();
        assertThat(mine.get("podium")).isEmpty();
    }

    @Test
    void otherPeopleCannotSeeAnotherClassroomsRanking() throws Exception {
        Fixture f = createFixture();
        getAs(f.otherTeacherToken(), "/api/classrooms/" + f.classroomId() + "/top?month=" + MONTH).andExpect(status().isForbidden());
        getAs(f.otherStudentToken(), "/api/students/" + f.student().id() + "/top?month=" + MONTH).andExpect(status().isForbidden());
        getAs(f.otherParentToken(), "/api/students/" + f.student().id() + "/top?month=" + MONTH).andExpect(status().isForbidden());
    }

    @Test
    void studentsAndParentsCannotOpenTheTeacherRanking() throws Exception {
        Fixture f = createFixture();
        getAs(f.studentToken(), "/api/classrooms/" + f.classroomId() + "/top?month=" + MONTH).andExpect(status().isForbidden());
        getAs(f.parentToken(), "/api/classrooms/" + f.classroomId() + "/top?month=" + MONTH).andExpect(status().isForbidden());
    }

    @Test
    void invalidMonthIs400() throws Exception {
        Fixture f = createFixture();
        getAs(f.teacherToken(), "/api/classrooms/" + f.classroomId() + "/top?month=2026-13").andExpect(status().isBadRequest());
        getAs(f.studentToken(), "/api/students/" + f.student().id() + "/top?month=nope").andExpect(status().isBadRequest());
    }
}
