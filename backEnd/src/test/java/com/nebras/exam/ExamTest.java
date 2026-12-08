package com.nebras.exam;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.nebras.support.IntegrationTest;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** الاختبارات الدورية: النافذة، محاولة واحدة، عدم تسريب الإجابات، التصحيح، والعزل. */
class ExamTest extends IntegrationTest {

    /** سؤال في بنك المعلم: الاختيار الأول صحيح. يرجع {id, correctOptionId, optionIds}. */
    private record Q(long id, long correctId, long wrongId) {}

    private Q question(Fixture f, String token) throws Exception {
        List<Map<String, Object>> opts = new ArrayList<>();
        opts.add(Map.of("text", "صح", "correct", true));
        opts.add(Map.of("text", "غلط", "correct", false));
        long id = read(postJson(token, "/api/questions", Map.of("body", "س " + System.nanoTime(), "unit", "الجبر",
                "difficulty", 2, "options", opts)).andExpect(status().isCreated())).get("id").asLong();
        JsonNode q = read(getAs(token, "/api/questions/" + id));
        long correct = q.get("options").get(0).get("id").asLong();
        long wrong = q.get("options").get(1).get("id").asLong();
        return new Q(id, correct, wrong);
    }

    private long exam(Fixture f, OffsetDateTime opens, OffsetDateTime closes, int duration, long... questionIds) throws Exception {
        List<Long> ids = new ArrayList<>();
        for (long q : questionIds) ids.add(q);
        return read(postJson(f.teacherToken(), "/api/classrooms/" + f.classroomId() + "/exams",
                Map.of("title", "امتحان", "opensAt", opens.toString(), "closesAt", closes.toString(),
                        "durationMinutes", duration, "questionIds", ids)).andExpect(status().isCreated())).get("id").asLong();
    }

    private static OffsetDateTime now() { return OffsetDateTime.now(); }

    private JsonNode start(String token, long examId) throws Exception {
        return read(postJson(token, "/api/exams/" + examId + "/start", Map.of()).andExpect(status().isOk()));
    }

    private void answer(String token, long attemptId, boolean submit, Object... pairs) throws Exception {
        List<Map<String, Object>> list = new ArrayList<>();
        for (int i = 0; i < pairs.length; i += 2) list.add(Map.of("questionId", pairs[i], "optionId", pairs[i + 1]));
        putJson(token, "/api/attempts/" + attemptId + "/answers", Map.of("answers", list, "submit", submit))
                .andExpect(status().isOk());
    }

    @Test
    void examCannotUseAQuestionFromAnotherTeachersBank() throws Exception {
        Fixture f = createFixture();
        Q theirs = question(f, f.otherTeacherToken());
        postJson(f.teacherToken(), "/api/classrooms/" + f.classroomId() + "/exams",
                Map.of("title", "x", "opensAt", now().minusHours(1).toString(), "closesAt", now().plusHours(1).toString(),
                        "durationMinutes", 30, "questionIds", List.of(theirs.id()))).andExpect(status().isBadRequest());
    }

    @Test
    void closesMustBeAfterOpensAndLongEnoughForTheDuration() throws Exception {
        Fixture f = createFixture();
        Q q = question(f, f.teacherToken());
        postJson(f.teacherToken(), "/api/classrooms/" + f.classroomId() + "/exams",
                Map.of("title", "x", "opensAt", now().plusHours(2).toString(), "closesAt", now().plusHours(1).toString(),
                        "durationMinutes", 30, "questionIds", List.of(q.id()))).andExpect(status().isBadRequest());
        postJson(f.teacherToken(), "/api/classrooms/" + f.classroomId() + "/exams",
                Map.of("title", "x", "opensAt", now().minusMinutes(10).toString(), "closesAt", now().plusMinutes(10).toString(),
                        "durationMinutes", 60, "questionIds", List.of(q.id()))).andExpect(status().isBadRequest());
    }

    @Test
    void studentCannotStartBeforeOpeningAndCanStartWhileOpen() throws Exception {
        Fixture f = createFixture();
        Q q = question(f, f.teacherToken());
        long future = exam(f, now().plusHours(1), now().plusHours(3), 30, q.id());
        postJson(f.studentToken(), "/api/exams/" + future + "/start", Map.of()).andExpect(status().isConflict());

        long open = exam(f, now().minusMinutes(5), now().plusHours(2), 30, q.id());
        JsonNode view = start(f.studentToken(), open);
        assertThat(view.get("submitted").asBoolean()).isFalse();
        assertThat(view.get("questions")).hasSize(1);
    }

    @Test
    void correctAnswerIsNeverSentToTheStudentDuringTheExam() throws Exception {
        Fixture f = createFixture();
        Q q = question(f, f.teacherToken());
        long id = exam(f, now().minusMinutes(5), now().plusHours(2), 30, q.id());
        String body = start(f.studentToken(), id).toString();
        assertThat(body).doesNotContain("\"correct\"");
    }

    @Test
    void theAttemptIsOnlyOnceAndTheScoreIsComputed() throws Exception {
        Fixture f = createFixture();
        Q q1 = question(f, f.teacherToken());
        Q q2 = question(f, f.teacherToken());
        long id = exam(f, now().minusMinutes(5), now().plusHours(2), 30, q1.id(), q2.id());

        JsonNode first = start(f.studentToken(), id);
        long attempt = first.get("attemptId").asLong();
        answer(f.studentToken(), attempt, true, q1.id(), q1.correctId(), q2.id(), q2.wrongId());

        assertThat(start(f.studentToken(), id).get("submitted").asBoolean()).isTrue();
        postJson(f.studentToken(), "/api/exams/" + id + "/start", Map.of()).andExpect(status().isOk());
        putJson(f.studentToken(), "/api/attempts/" + attempt + "/answers",
                Map.of("answers", List.of(Map.of("questionId", q1.id(), "optionId", q1.wrongId())), "submit", false))
                .andExpect(status().isConflict());

        JsonNode mine = read(getAs(f.studentToken(), "/api/students/" + f.student().id() + "/exams"));
        JsonNode row = mine.get(0);
        assertThat(row.get("myState").asText()).isEqualTo("SUBMITTED");
        assertThat(row.get("myScore").decimalValue().intValue()).isEqualTo(1);
        assertThat(row.get("maxScore").decimalValue().intValue()).isEqualTo(2);
    }

    @Test
    void correctAnswersAndExplanationsAppearOnlyAfterTheExamCloses() throws Exception {
        Fixture f = createFixture();
        Q q = question(f, f.teacherToken());
        long id = exam(f, now().minusMinutes(5), now().plusHours(2), 30, q.id());
        long attempt = start(f.studentToken(), id).get("attemptId").asLong();
        answer(f.studentToken(), attempt, true, q.id(), q.wrongId());

        JsonNode during = read(getAs(f.studentToken(), "/api/exams/" + id + "/result"));
        assertThat(during.get("closed").asBoolean()).isFalse();
        assertThat(during.get("questions").get(0).get("correctText").isNull()).isTrue();
        assertThat(during.get("questions").get(0).get("correct").asBoolean()).isFalse();
    }

    @Test
    void teacherSeesResultsAndQuestionAccuracy() throws Exception {
        Fixture f = createFixture();
        Q q = question(f, f.teacherToken());
        long id = exam(f, now().minusMinutes(5), now().plusHours(2), 30, q.id());
        long attempt = start(f.studentToken(), id).get("attemptId").asLong();
        answer(f.studentToken(), attempt, true, q.id(), q.correctId());

        JsonNode results = read(getAs(f.teacherToken(), "/api/exams/" + id + "/results"));
        assertThat(results.get("students").get(0).get("state").asText()).isEqualTo("SUBMITTED");
        assertThat(results.get("questions").get(0).get("correctPercent").asInt()).isEqualTo(100);
    }

    @Test
    void examWithAttemptsCannotBeEditedOrDeletedButUnusedOnesCan() throws Exception {
        Fixture f = createFixture();
        Q q = question(f, f.teacherToken());
        long used = exam(f, now().minusMinutes(5), now().plusHours(2), 30, q.id());
        start(f.studentToken(), used);
        Map<String, Object> change = Map.of("title", "تغيير", "opensAt", now().minusMinutes(5).toString(),
                "closesAt", now().plusHours(2).toString(), "durationMinutes", 30, "questionIds", List.of(q.id()));
        putJson(f.teacherToken(), "/api/exams/" + used, change).andExpect(status().isConflict());
        deleteAs(f.teacherToken(), "/api/exams/" + used).andExpect(status().isConflict());

        long fresh = exam(f, now().plusHours(1), now().plusHours(3), 30, q.id());
        deleteAs(f.teacherToken(), "/api/exams/" + fresh).andExpect(status().isNoContent());
    }

    @Test
    void otherStudentsAndTeachersCannotOpenAnotherClassroomsExam() throws Exception {
        Fixture f = createFixture();
        Q q = question(f, f.teacherToken());
        long id = exam(f, now().minusMinutes(5), now().plusHours(2), 30, q.id());
        postJson(f.otherStudentToken(), "/api/exams/" + id + "/start", Map.of()).andExpect(status().isForbidden());
        getAs(f.otherTeacherToken(), "/api/exams/" + id + "/results").andExpect(status().isForbidden());
        getAs(f.parentToken(), "/api/students/" + f.otherStudent().id() + "/exams").andExpect(status().isForbidden());
        getAs(f.parentToken(), "/api/students/" + f.student().id() + "/exams").andExpect(status().isOk());
    }

    @Test
    void answerOptionMustBelongToItsQuestion() throws Exception {
        Fixture f = createFixture();
        Q a = question(f, f.teacherToken());
        Q b = question(f, f.teacherToken());
        long id = exam(f, now().minusMinutes(5), now().plusHours(2), 30, a.id());
        long attempt = start(f.studentToken(), id).get("attemptId").asLong();
        putJson(f.studentToken(), "/api/attempts/" + attempt + "/answers",
                Map.of("answers", List.of(Map.of("questionId", a.id(), "optionId", b.correctId())), "submit", false))
                .andExpect(status().isBadRequest());
    }
}
