package com.nebras.question;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.nebras.support.IntegrationTest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/** بنك الأسئلة: كل مدرس يرى أسئلته فقط (تعدد المدرسين). */
class QuestionBankTest extends IntegrationTest {
    @Autowired JdbcTemplate jdbc;

    private Map<String, Object> request(String body, String unit, Integer difficulty, int correct, String... texts) {
        List<Map<String, Object>> options = new ArrayList<>();
        for (int i = 0; i < texts.length; i++) options.add(Map.of("text", texts[i], "correct", i == correct));
        Map<String, Object> m = new HashMap<>();
        m.put("body", body);
        m.put("unit", unit);
        m.put("difficulty", difficulty);
        m.put("options", options);
        return m;
    }

    private Map<String, Object> simple(String body) {
        return request(body, "الجبر", 2, 0, "أ", "ب", "ج", "د");
    }

    private long create(String token, Map<String, Object> body) throws Exception {
        return read(postJson(token, "/api/questions", body).andExpect(status().isCreated())).get("id").asLong();
    }

    private JsonNode list(String token, String query) throws Exception {
        return read(getAs(token, "/api/questions" + query).andExpect(status().isOk()));
    }

    // ---------- الأساسيات ----------

    @Test
    void teacherCreatesAQuestionAndSeesItWithTheCorrectOption() throws Exception {
        Fixture f = createFixture();
        long id = create(f.teacherToken(), request("ما ناتج 2+2؟", "الحساب", 1, 1, "3", "4", "5"));

        JsonNode q = read(getAs(f.teacherToken(), "/api/questions/" + id).andExpect(status().isOk()));
        assertThat(q.get("body").asText()).isEqualTo("ما ناتج 2+2؟");
        assertThat(q.get("unit").asText()).isEqualTo("الحساب");
        assertThat(q.get("difficulty").asInt()).isEqualTo(1);
        assertThat(q.get("used").asBoolean()).isFalse();
        assertThat(q.get("options")).hasSize(3);
        assertThat(q.get("options").get(1).get("text").asText()).isEqualTo("4");
        assertThat(q.get("options").get(1).get("correct").asBoolean()).isTrue();
        assertThat(q.get("options").get(0).get("correct").asBoolean()).isFalse();

        assertThat(list(f.teacherToken(), "")).hasSize(1);
    }

    @Test
    void defaultScoreIsOne() throws Exception {
        Fixture f = createFixture();
        long id = create(f.teacherToken(), simple("سؤال"));
        assertThat(read(getAs(f.teacherToken(), "/api/questions/" + id)).get("score").decimalValue()).isEqualByComparingTo("1");
    }

    // ---------- العزل بين المدرسين ----------

    @Test
    void aTeacherNeverSeesOrTouchesAnotherTeachersQuestions() throws Exception {
        Fixture f = createFixture();
        long id = create(f.teacherToken(), simple("سؤال خاص"));
        String other = f.otherTeacherToken();

        assertThat(list(other, "")).isEmpty();
        getAs(other, "/api/questions/" + id).andExpect(status().isNotFound());
        putJson(other, "/api/questions/" + id, simple("تغيير")).andExpect(status().isNotFound());
        deleteAs(other, "/api/questions/" + id).andExpect(status().isNotFound());
        postJson(other, "/api/questions/" + id + "/copy", Map.of()).andExpect(status().isNotFound());

        // السؤال لم يتأثر
        assertThat(read(getAs(f.teacherToken(), "/api/questions/" + id)).get("body").asText()).isEqualTo("سؤال خاص");
    }

    @Test
    void eachTeacherHasHisOwnBankAndUnits() throws Exception {
        Fixture f = createFixture();
        create(f.teacherToken(), request("س1", "الهندسة", 2, 0, "أ", "ب"));
        create(f.otherTeacherToken(), request("س2", "الفيزياء", 2, 0, "أ", "ب"));

        assertThat(list(f.teacherToken(), "")).hasSize(1);
        assertThat(list(f.otherTeacherToken(), "")).hasSize(1);
        assertThat(read(getAs(f.teacherToken(), "/api/questions/units")).toString()).contains("الهندسة").doesNotContain("الفيزياء");
    }

    @Test
    void adminCanOpenAnyQuestionForSupportButTheListShowsOnlyOwn() throws Exception {
        Fixture f = createFixture();
        long id = create(f.teacherToken(), simple("سؤال"));

        getAs(f.adminToken(), "/api/questions/" + id).andExpect(status().isOk());
        assertThat(list(f.adminToken(), "").toString()).doesNotContain("\"id\":" + id + ",");
    }

    @Test
    void studentsAndParentsCannotUseTheBank() throws Exception {
        Fixture f = createFixture();
        for (String token : List.of(f.studentToken(), f.parentToken())) {
            getAs(token, "/api/questions").andExpect(status().isForbidden());
            getAs(token, "/api/questions/units").andExpect(status().isForbidden());
            postJson(token, "/api/questions", simple("س")).andExpect(status().isForbidden());
        }
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/questions"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- قواعد الاختيارات ----------

    @Test
    void optionAndFieldRulesAreEnforced() throws Exception {
        Fixture f = createFixture();
        String t = f.teacherToken();

        // لا صحيح / أكثر من صحيح
        List<Map<String, Object>> none = List.of(Map.of("text", "أ", "correct", false), Map.of("text", "ب", "correct", false));
        List<Map<String, Object>> two = List.of(Map.of("text", "أ", "correct", true), Map.of("text", "ب", "correct", true));
        for (List<Map<String, Object>> options : List.of(none, two)) {
            Map<String, Object> m = simple("س");
            m.put("options", options);
            postJson(t, "/api/questions", m).andExpect(status().isBadRequest());
        }

        // اختيار واحد فقط / سبعة اختيارات
        postJson(t, "/api/questions", request("س", "ع", 1, 0, "أ")).andExpect(status().isBadRequest());
        postJson(t, "/api/questions", request("س", "ع", 1, 0, "1", "2", "3", "4", "5", "6", "7")).andExpect(status().isBadRequest());

        // اختيارات مكررة
        postJson(t, "/api/questions", request("س", "ع", 1, 0, "أ", "أ")).andExpect(status().isBadRequest());

        // نص فارغ، صعوبة خارج النطاق، درجة خارج النطاق
        postJson(t, "/api/questions", request(" ", "ع", 1, 0, "أ", "ب")).andExpect(status().isBadRequest());
        postJson(t, "/api/questions", request("س", "ع", 9, 0, "أ", "ب")).andExpect(status().isBadRequest());
        Map<String, Object> lowScore = simple("س");
        lowScore.put("score", 0.1);
        postJson(t, "/api/questions", lowScore).andExpect(status().isBadRequest());
        Map<String, Object> highScore = simple("س");
        highScore.put("score", 25);
        postJson(t, "/api/questions", highScore).andExpect(status().isBadRequest());

        assertThat(list(t, "")).isEmpty();
    }

    // ---------- التعديل والحذف والنسخ ----------

    @Test
    void updateReplacesTheFieldsAndTheOptions() throws Exception {
        Fixture f = createFixture();
        long id = create(f.teacherToken(), request("قديم", "أ", 1, 0, "1", "2", "3"));

        Map<String, Object> changed = request("جديد", "ب", 4, 1, "x", "y");
        changed.put("score", 2.5);
        changed.put("explanation", "لأن y أصح");
        putJson(f.teacherToken(), "/api/questions/" + id, changed).andExpect(status().isNoContent());

        JsonNode q = read(getAs(f.teacherToken(), "/api/questions/" + id));
        assertThat(q.get("body").asText()).isEqualTo("جديد");
        assertThat(q.get("unit").asText()).isEqualTo("ب");
        assertThat(q.get("difficulty").asInt()).isEqualTo(4);
        assertThat(q.get("score").decimalValue()).isEqualByComparingTo("2.5");
        assertThat(q.get("explanation").asText()).isEqualTo("لأن y أصح");
        assertThat(q.get("options")).hasSize(2);
        assertThat(q.get("options").get(1).get("correct").asBoolean()).isTrue();
    }

    @Test
    void anUnusedQuestionCanBeDeleted() throws Exception {
        Fixture f = createFixture();
        long id = create(f.teacherToken(), simple("س"));
        deleteAs(f.teacherToken(), "/api/questions/" + id).andExpect(status().isNoContent());
        getAs(f.teacherToken(), "/api/questions/" + id).andExpect(status().isNotFound());
        assertThat(list(f.teacherToken(), "")).isEmpty();
    }

    @Test
    void aQuestionUsedInAnExamCannotBeEditedOrDeletedButCanBeCopied() throws Exception {
        Fixture f = createFixture();
        long id = create(f.teacherToken(), simple("مستخدم"));
        Long exam = jdbc.queryForObject(
                "insert into exams(classroom_id, title, opens_at, closes_at, duration_min) "
                        + "values (?, 'اختبار', now(), now() + interval '1 hour', 30) returning id", Long.class, f.classroomId());
        jdbc.update("insert into exam_questions(exam_id, question_id, position) values (?, ?, 1)", exam, id);

        assertThat(read(getAs(f.teacherToken(), "/api/questions/" + id)).get("used").asBoolean()).isTrue();
        putJson(f.teacherToken(), "/api/questions/" + id, simple("تعديل")).andExpect(status().isConflict());
        deleteAs(f.teacherToken(), "/api/questions/" + id).andExpect(status().isConflict());

        long copyId = read(postJson(f.teacherToken(), "/api/questions/" + id + "/copy", Map.of()).andExpect(status().isCreated())).get("id").asLong();
        JsonNode copy = read(getAs(f.teacherToken(), "/api/questions/" + copyId));
        assertThat(copyId).isNotEqualTo(id);
        assertThat(copy.get("used").asBoolean()).isFalse();
        assertThat(copy.get("body").asText()).isEqualTo("مستخدم");
        assertThat(copy.get("options")).hasSize(4);
        putJson(f.teacherToken(), "/api/questions/" + copyId, simple("النسخة بعد التعديل")).andExpect(status().isNoContent());
    }

    @Test
    void aCopyBelongsToWhoeverCopiedIt() throws Exception {
        Fixture f = createFixture();
        long id = create(f.teacherToken(), simple("سؤال"));

        long copyId = read(postJson(f.adminToken(), "/api/questions/" + id + "/copy", Map.of()).andExpect(status().isCreated())).get("id").asLong();

        // النسخة للمدير، فلا يراها المدرس الأصلي
        getAs(f.teacherToken(), "/api/questions/" + copyId).andExpect(status().isNotFound());
        assertThat(list(f.teacherToken(), "")).hasSize(1);
    }

    // ---------- البحث ----------

    @Test
    void filtersByUnitDifficultyAndText() throws Exception {
        Fixture f = createFixture();
        String t = f.teacherToken();
        create(t, request("حل المعادلة س+1=3", "الجبر", 2, 0, "أ", "ب"));
        create(t, request("مساحة المثلث", "الهندسة", 3, 0, "أ", "ب"));
        create(t, request("حل المتباينة", "الجبر", 4, 0, "أ", "ب"));

        assertThat(list(t, "")).hasSize(3);
        assertThat(list(t, "?unit=الجبر")).hasSize(2);
        assertThat(list(t, "?unit=الجبر&difficulty=4")).hasSize(1);
        assertThat(list(t, "?q=المثلث")).hasSize(1);
        assertThat(list(t, "?unit=الفيزياء")).isEmpty();
    }
}
