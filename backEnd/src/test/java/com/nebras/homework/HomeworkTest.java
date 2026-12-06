package com.nebras.homework;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.nebras.support.IntegrationTest;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class HomeworkTest extends IntegrationTest {
    private static final ZoneId CAIRO = ZoneId.of("Africa/Cairo");

    private static String inDays(int days) {
        return LocalDate.now(CAIRO).plusDays(days).toString();
    }

    private long publish(Fixture f, String title, String dueDate) throws Exception {
        return read(postJson(f.teacherToken(), "/api/classrooms/" + f.classroomId() + "/homework",
                Map.of("title", title, "details", "ص 42 و43", "dueDate", dueDate)).andExpect(status().isCreated())).get("id").asLong();
    }

    private Map<String, Object> mark(long studentId, String status, String grade, String feedback) {
        Map<String, Object> m = new HashMap<>();
        m.put("studentId", studentId);
        m.put("status", status);
        m.put("grade", grade);
        m.put("feedback", feedback);
        return m;
    }

    private JsonNode saveMarks(Fixture f, long homeworkId, Map<String, Object>... entries) throws Exception {
        return read(putJson(f.teacherToken(), "/api/homework/" + homeworkId + "/submissions", Map.of("entries", List.of(entries)))
                .andExpect(status().isOk()));
    }

    private int notifications(String token) throws Exception {
        return read(getAs(token, "/api/notifications").andExpect(status().isOk())).size();
    }

    private JsonNode myHomework(String token, long studentId) throws Exception {
        return read(getAs(token, "/api/students/" + studentId + "/homework").andExpect(status().isOk()));
    }

    // ---------- النشر والعرض ----------

    @Test
    void publishingNotifiesTheParentsOfTheClassroomOnly() throws Exception {
        Fixture f = createFixture();
        publish(f, "حل تمارين", inDays(3));

        assertThat(notifications(f.parentToken())).isEqualTo(1);
        assertThat(notifications(f.otherParentToken())).isZero();

        JsonNode list = read(getAs(f.teacherToken(), "/api/classrooms/" + f.classroomId() + "/homework").andExpect(status().isOk()));
        assertThat(list).hasSize(1);
        assertThat(list.get(0).get("submittedCount").asInt()).isZero();
        assertThat(list.get(0).get("totalStudents").asInt()).isEqualTo(1);
        assertThat(list.get(0).get("overdue").asBoolean()).isFalse();
    }

    @Test
    void aParentWithTwoChildrenInTheClassroomGetsOneNotification() throws Exception {
        Fixture f = createFixture();
        TestUser brother = createUser(f.adminToken(), "STUDENT");
        addStudent(f.adminToken(), f.classroomId(), brother.id());
        linkParent(f.adminToken(), f.parent().id(), brother.id());

        publish(f, "واجب", inDays(2));
        assertThat(notifications(f.parentToken())).isEqualTo(1);
    }

    @Test
    void detailListsEveryStudentAsNotSubmittedByDefault() throws Exception {
        Fixture f = createFixture();
        long id = publish(f, "واجب", inDays(1));

        JsonNode d = read(getAs(f.teacherToken(), "/api/homework/" + id).andExpect(status().isOk()));
        assertThat(d.get("rows")).hasSize(1);
        assertThat(d.get("rows").get(0).get("status").isNull()).isTrue();
        assertThat(d.get("rows").get(0).get("reminded").asBoolean()).isFalse();
    }

    @Test
    void aPastDueDateIsMarkedOverdue() throws Exception {
        Fixture f = createFixture();
        long id = publish(f, "قديم", inDays(-2));
        assertThat(read(getAs(f.teacherToken(), "/api/homework/" + id)).get("overdue").asBoolean()).isTrue();
    }

    // ---------- الحالات والتقييم ----------

    @SuppressWarnings("unchecked")
    @Test
    void markingSubmissionsUpdatesCountsAndWhatTheStudentAndParentSee() throws Exception {
        Fixture f = createFixture();
        long id = publish(f, "واجب", inDays(2));

        saveMarks(f, id, mark(f.student().id(), "SUBMITTED", null, null));

        JsonNode list = read(getAs(f.teacherToken(), "/api/classrooms/" + f.classroomId() + "/homework"));
        assertThat(list.get(0).get("submittedCount").asInt()).isEqualTo(1);
        assertThat(myHomework(f.studentToken(), f.student().id()).get(0).get("status").asText()).isEqualTo("SUBMITTED");
        assertThat(myHomework(f.parentToken(), f.student().id()).get(0).get("status").asText()).isEqualTo("SUBMITTED");
    }

    @SuppressWarnings("unchecked")
    @Test
    void lateCountsAsSubmittedButRedoDoesNot() throws Exception {
        Fixture f = createFixture();
        TestUser second = createUser(f.adminToken(), "STUDENT");
        addStudent(f.adminToken(), f.classroomId(), second.id());
        long id = publish(f, "واجب", inDays(1));

        saveMarks(f, id, mark(f.student().id(), "LATE", null, null), mark(second.id(), "REDO", null, "أعد الحل"));

        JsonNode list = read(getAs(f.teacherToken(), "/api/classrooms/" + f.classroomId() + "/homework"));
        assertThat(list.get(0).get("submittedCount").asInt()).isEqualTo(1);
        assertThat(list.get(0).get("totalStudents").asInt()).isEqualTo(2);
    }

    @SuppressWarnings("unchecked")
    @Test
    void parentIsNotifiedOnlyWhenGradeOrRedoOrFeedbackChanges() throws Exception {
        Fixture f = createFixture();
        long id = publish(f, "واجب", inDays(2));
        assertThat(notifications(f.parentToken())).isEqualTo(1); // الواجب الجديد

        // مجرد تسليم بلا تقييم ولا ملاحظة: لا إشعار
        assertThat(saveMarks(f, id, mark(f.student().id(), "SUBMITTED", null, null)).get("parentsNotified").asInt()).isZero();
        assertThat(notifications(f.parentToken())).isEqualTo(1);

        // تقييم جديد: إشعار
        assertThat(saveMarks(f, id, mark(f.student().id(), "SUBMITTED", "GOOD", null)).get("parentsNotified").asInt()).isEqualTo(1);
        assertThat(notifications(f.parentToken())).isEqualTo(2);

        // نفس القيم مرة أخرى: لا إشعار جديد
        assertThat(saveMarks(f, id, mark(f.student().id(), "SUBMITTED", "GOOD", null)).get("parentsNotified").asInt()).isZero();
        assertThat(notifications(f.parentToken())).isEqualTo(2);

        // طلب إعادة: إشعار
        saveMarks(f, id, mark(f.student().id(), "REDO", "GOOD", "الخط غير واضح"));
        assertThat(notifications(f.parentToken())).isEqualTo(3);
    }

    @SuppressWarnings("unchecked")
    @Test
    void gradeAndFeedbackAreVisibleToTheFamily() throws Exception {
        Fixture f = createFixture();
        long id = publish(f, "واجب", inDays(2));
        saveMarks(f, id, mark(f.student().id(), "SUBMITTED", "EXCELLENT", "شغل رائع"));

        JsonNode mine = myHomework(f.parentToken(), f.student().id()).get(0);
        assertThat(mine.get("grade").asText()).isEqualTo("EXCELLENT");
        assertThat(mine.get("feedback").asText()).isEqualTo("شغل رائع");
    }

    @SuppressWarnings("unchecked")
    @Test
    void clearingTheStatusMeansNotSubmittedAgain() throws Exception {
        Fixture f = createFixture();
        long id = publish(f, "واجب", inDays(2));
        saveMarks(f, id, mark(f.student().id(), "SUBMITTED", "GOOD", "جيد"));
        saveMarks(f, id, mark(f.student().id(), null, null, null));

        assertThat(myHomework(f.studentToken(), f.student().id()).get(0).get("status").isNull()).isTrue();
        assertThat(read(getAs(f.teacherToken(), "/api/classrooms/" + f.classroomId() + "/homework")).get(0).get("submittedCount").asInt()).isZero();
    }

    // ---------- التذكير ----------

    @SuppressWarnings("unchecked")
    @Test
    void reminderGoesOncePerStudentAndSkipsThoseWhoSubmitted() throws Exception {
        Fixture f = createFixture();
        TestUser done = createUser(f.adminToken(), "STUDENT");
        addStudent(f.adminToken(), f.classroomId(), done.id());
        long id = publish(f, "واجب", inDays(1));
        saveMarks(f, id, mark(done.id(), "SUBMITTED", null, null));
        int before = notifications(f.parentToken());

        JsonNode first = read(postJson(f.teacherToken(), "/api/homework/" + id + "/remind",
                Map.of("studentIds", List.of(f.student().id(), done.id()))).andExpect(status().isOk()));
        assertThat(first.get("sent").asInt()).isEqualTo(1);
        assertThat(first.get("skipped").asInt()).isEqualTo(1);
        assertThat(notifications(f.parentToken())).isEqualTo(before + 1);

        JsonNode second = read(postJson(f.teacherToken(), "/api/homework/" + id + "/remind",
                Map.of("studentIds", List.of(f.student().id()))).andExpect(status().isOk()));
        assertThat(second.get("sent").asInt()).isZero();
        assertThat(second.get("skipped").asInt()).isEqualTo(1);
        assertThat(notifications(f.parentToken())).isEqualTo(before + 1);

        assertThat(read(getAs(f.teacherToken(), "/api/homework/" + id)).get("rows").toString()).contains("\"reminded\":true");
    }

    // ---------- التعديل والحذف ----------

    @Test
    void homeworkCanBeEditedAndDeleted() throws Exception {
        Fixture f = createFixture();
        long id = publish(f, "قبل", inDays(1));

        putJson(f.teacherToken(), "/api/homework/" + id, Map.of("title", "بعد", "details", "", "dueDate", inDays(5)))
                .andExpect(status().isNoContent());
        JsonNode edited = read(getAs(f.teacherToken(), "/api/homework/" + id));
        assertThat(edited.get("title").asText()).isEqualTo("بعد");
        assertThat(edited.get("dueDate").asText()).isEqualTo(inDays(5));

        deleteAs(f.teacherToken(), "/api/homework/" + id).andExpect(status().isNoContent());
        getAs(f.teacherToken(), "/api/homework/" + id).andExpect(status().isNotFound());
        assertThat(read(getAs(f.teacherToken(), "/api/classrooms/" + f.classroomId() + "/homework"))).isEmpty();
    }

    @SuppressWarnings("unchecked")
    @Test
    void deletingHomeworkAlsoRemovesItsSubmissionsAndReminders() throws Exception {
        Fixture f = createFixture();
        long id = publish(f, "واجب", inDays(1));
        postJson(f.teacherToken(), "/api/homework/" + id + "/remind", Map.of("studentIds", List.of(f.student().id()))).andExpect(status().isOk());
        long second = publish(f, "ثانٍ", inDays(2));
        saveMarks(f, second, mark(f.student().id(), "SUBMITTED", null, null));

        deleteAs(f.teacherToken(), "/api/homework/" + id).andExpect(status().isNoContent());
        deleteAs(f.teacherToken(), "/api/homework/" + second).andExpect(status().isNoContent());
        assertThat(myHomework(f.studentToken(), f.student().id())).isEmpty();
    }

    // ---------- الصلاحيات والتحقق ----------

    @SuppressWarnings("unchecked")
    @Test
    void otherTeachersStudentsAndParentsCannotManageHomework() throws Exception {
        Fixture f = createFixture();
        long id = publish(f, "واجب", inDays(2));
        Map<String, Object> body = Map.of("title", "x", "details", "", "dueDate", inDays(2));

        getAs(f.otherTeacherToken(), "/api/classrooms/" + f.classroomId() + "/homework").andExpect(status().isForbidden());
        postJson(f.otherTeacherToken(), "/api/classrooms/" + f.classroomId() + "/homework", body).andExpect(status().isForbidden());
        getAs(f.otherTeacherToken(), "/api/homework/" + id).andExpect(status().isForbidden());
        putJson(f.otherTeacherToken(), "/api/homework/" + id, body).andExpect(status().isForbidden());
        deleteAs(f.otherTeacherToken(), "/api/homework/" + id).andExpect(status().isForbidden());
        putJson(f.otherTeacherToken(), "/api/homework/" + id + "/submissions",
                Map.of("entries", List.of(mark(f.student().id(), "SUBMITTED", null, null)))).andExpect(status().isForbidden());
        postJson(f.otherTeacherToken(), "/api/homework/" + id + "/remind", Map.of("studentIds", List.of(f.student().id()))).andExpect(status().isForbidden());

        postJson(f.studentToken(), "/api/classrooms/" + f.classroomId() + "/homework", body).andExpect(status().isForbidden());
        postJson(f.parentToken(), "/api/classrooms/" + f.classroomId() + "/homework", body).andExpect(status().isForbidden());
        putJson(f.studentToken(), "/api/homework/" + id + "/submissions",
                Map.of("entries", List.of(mark(f.student().id(), "SUBMITTED", "EXCELLENT", null)))).andExpect(status().isForbidden());
    }

    @Test
    void studentsAndParentsSeeOnlyTheirOwnClassroomsHomework() throws Exception {
        Fixture f = createFixture();
        publish(f, "فصلنا", inDays(2));
        postJson(f.otherTeacherToken(), "/api/classrooms/" + f.otherClassroomId() + "/homework",
                Map.of("title", "فصل آخر", "details", "", "dueDate", inDays(2))).andExpect(status().isCreated());

        JsonNode mine = myHomework(f.studentToken(), f.student().id());
        assertThat(mine).hasSize(1);
        assertThat(mine.get(0).get("title").asText()).isEqualTo("فصلنا");

        getAs(f.studentToken(), "/api/students/" + f.otherStudent().id() + "/homework").andExpect(status().isForbidden());
        getAs(f.parentToken(), "/api/students/" + f.otherStudent().id() + "/homework").andExpect(status().isForbidden());
    }

    @SuppressWarnings("unchecked")
    @Test
    void invalidInputIsRejected() throws Exception {
        Fixture f = createFixture();
        String url = "/api/classrooms/" + f.classroomId() + "/homework";
        postJson(f.teacherToken(), url, Map.of("title", " ", "dueDate", inDays(1))).andExpect(status().isBadRequest());
        postJson(f.teacherToken(), url, Map.of("title", "x")).andExpect(status().isBadRequest());

        long id = publish(f, "واجب", inDays(1));
        putJson(f.teacherToken(), "/api/homework/" + id + "/submissions",
                Map.of("entries", List.of(mark(f.student().id(), "SUBMITTED", null, "x".repeat(301))))).andExpect(status().isBadRequest());
        putJson(f.teacherToken(), "/api/homework/" + id + "/submissions",
                Map.of("entries", List.of(mark(f.otherStudent().id(), "SUBMITTED", null, null)))).andExpect(status().isBadRequest());
        postJson(f.teacherToken(), "/api/homework/" + id + "/remind", Map.of("studentIds", List.of(f.otherStudent().id()))).andExpect(status().isBadRequest());
        getAs(f.teacherToken(), "/api/homework/999999999").andExpect(status().isNotFound());
    }

    // ---------- اقتراح تقييم الواجب الشهري ----------

    @SuppressWarnings("unchecked")
    @Test
    void summarySuggestsStarsFromTheSubmissionRate() throws Exception {
        Fixture f = createFixture();
        String today = LocalDate.now(CAIRO).toString();
        long first = publish(f, "واحد", today);
        publish(f, "اثنان", today);
        saveMarks(f, first, mark(f.student().id(), "SUBMITTED", null, null));

        JsonNode rows = read(getAs(f.teacherToken(),
                "/api/classrooms/" + f.classroomId() + "/homework-summary?month=" + YearMonth.now(CAIRO)).andExpect(status().isOk()));
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).get("submitted").asInt()).isEqualTo(1);
        assertThat(rows.get(0).get("total").asInt()).isEqualTo(2);
        assertThat(rows.get(0).get("suggestedStars").asInt()).isEqualTo(2);
    }

    @Test
    void summaryHasNoSuggestionWhenNoHomeworkIsDueInTheMonth() throws Exception {
        Fixture f = createFixture();
        JsonNode rows = read(getAs(f.teacherToken(), "/api/classrooms/" + f.classroomId() + "/homework-summary?month=2020-01").andExpect(status().isOk()));
        assertThat(rows.get(0).get("total").asInt()).isZero();
        assertThat(rows.get(0).get("suggestedStars").isNull()).isTrue();
        getAs(f.teacherToken(), "/api/classrooms/" + f.classroomId() + "/homework-summary?month=bad").andExpect(status().isBadRequest());
        getAs(f.otherTeacherToken(), "/api/classrooms/" + f.classroomId() + "/homework-summary?month=2020-01").andExpect(status().isForbidden());
    }
}
