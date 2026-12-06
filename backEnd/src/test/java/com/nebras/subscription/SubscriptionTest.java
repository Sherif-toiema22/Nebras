package com.nebras.subscription;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.nebras.support.IntegrationTest;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SubscriptionTest extends IntegrationTest {
    /** الشهر الحالي: الطلاب في الاختبارات أُنشئت حساباتهم الآن، فلا تظهر في شهور سابقة. */
    private static final String MONTH = YearMonth.now().toString();

    private JsonNode sheet(Fixture f) throws Exception {
        return read(getAs(f.teacherToken(), "/api/classrooms/" + f.classroomId() + "/subscriptions?month=" + MONTH).andExpect(status().isOk()));
    }

    private JsonNode row(JsonNode sheet, long studentId) {
        for (JsonNode r : sheet.get("rows")) if (r.get("studentId").asLong() == studentId) return r;
        throw new IllegalStateException("student not in sheet: " + studentId);
    }

    private void setPaid(Fixture f, long studentId, boolean paid) throws Exception {
        putJson(f.teacherToken(), "/api/subscriptions",
                Map.of("classroomId", f.classroomId(), "month", MONTH, "entries", List.of(Map.of("studentId", studentId, "paid", paid))))
                .andExpect(status().isOk());
    }

    /** طالب إضافي في فصل الـ fixture. */
    private TestUser extraStudent(Fixture f) throws Exception {
        TestUser s = createUser(f.adminToken(), "STUDENT");
        addStudent(f.adminToken(), f.classroomId(), s.id());
        return s;
    }

    @Test
    void sheetShowsTheFullFeeAndNothingPaidByDefault() throws Exception {
        Fixture f = createFixture();
        JsonNode s = sheet(f);

        assertThat(s.get("fee").decimalValue()).isEqualByComparingTo("200");
        assertThat(s.get("discountPercent").asInt()).isEqualTo(25);
        JsonNode r = row(s, f.student().id());
        assertThat(r.get("amount").decimalValue()).isEqualByComparingTo("200");
        assertThat(r.get("paid").asBoolean()).isFalse();
        assertThat(r.get("siblingDiscount").asBoolean()).isFalse();
        assertThat(s.get("unpaidCount").asInt()).isEqualTo(1);
        assertThat(s.get("paidTotal").decimalValue()).isEqualByComparingTo("0");
    }

    @Test
    void markingPaidAndUnmarkingUpdatesTheSheetAndTotals() throws Exception {
        Fixture f = createFixture();

        setPaid(f, f.student().id(), true);
        JsonNode paid = sheet(f);
        assertThat(row(paid, f.student().id()).get("paid").asBoolean()).isTrue();
        assertThat(row(paid, f.student().id()).get("paidAt").isNull()).isFalse();
        assertThat(paid.get("paidTotal").decimalValue()).isEqualByComparingTo("200");
        assertThat(paid.get("paidCount").asInt()).isEqualTo(1);

        setPaid(f, f.student().id(), false);
        JsonNode unpaid = sheet(f);
        assertThat(row(unpaid, f.student().id()).get("paid").asBoolean()).isFalse();
        assertThat(row(unpaid, f.student().id()).get("paidAt").isNull()).isTrue();
        assertThat(unpaid.get("paidTotal").decimalValue()).isEqualByComparingTo("0");
    }

    @Test
    void siblingsSharingAParentPayTheDiscountedFee() throws Exception {
        Fixture f = createFixture();
        TestUser brother = extraStudent(f);
        linkParent(f.adminToken(), f.parent().id(), brother.id());

        JsonNode s = sheet(f);
        assertThat(row(s, f.student().id()).get("amount").decimalValue()).isEqualByComparingTo("150");
        assertThat(row(s, brother.id()).get("amount").decimalValue()).isEqualByComparingTo("150");
        assertThat(row(s, brother.id()).get("siblingDiscount").asBoolean()).isTrue();
        assertThat(s.get("expectedTotal").decimalValue()).isEqualByComparingTo("300");
    }

    @Test
    void siblingsInDifferentClassroomsStillGetTheDiscount() throws Exception {
        Fixture f = createFixture();
        // otherStudent في فصل معلم آخر، ونربطه بنفس ولي أمر f.student
        linkParent(f.adminToken(), f.parent().id(), f.otherStudent().id());

        assertThat(row(sheet(f), f.student().id()).get("amount").decimalValue()).isEqualByComparingTo("150");
        var forParent = read(getAs(f.parentToken(), "/api/students/" + f.student().id() + "/subscription?month=" + MONTH).andExpect(status().isOk()));
        assertThat(forParent.get("siblingDiscount").asBoolean()).isTrue();
    }

    @Test
    void anAlreadyRecordedAmountIsNotChangedWhenASiblingIsAddedLater() throws Exception {
        Fixture f = createFixture();
        setPaid(f, f.student().id(), true); // يُثبَّت 200

        TestUser brother = extraStudent(f);
        linkParent(f.adminToken(), f.parent().id(), brother.id());

        JsonNode s = sheet(f);
        assertThat(row(s, f.student().id()).get("amount").decimalValue()).isEqualByComparingTo("200");
        assertThat(row(s, brother.id()).get("amount").decimalValue()).isEqualByComparingTo("150");
    }

    @Test
    void aDeactivatedSiblingGivesNoDiscountAndIsNotListed() throws Exception {
        Fixture f = createFixture();
        TestUser brother = extraStudent(f);
        linkParent(f.adminToken(), f.parent().id(), brother.id());
        putJson(f.adminToken(), "/api/admin/users/" + brother.id() + "/active", Map.of("active", false)).andExpect(status().isOk());

        JsonNode s = sheet(f);
        assertThat(row(s, f.student().id()).get("amount").decimalValue()).isEqualByComparingTo("200");
        assertThat(s.get("rows")).hasSize(1);
    }

    @Test
    void studentsWhoJoinedAfterTheMonthAreNotListed() throws Exception {
        Fixture f = createFixture();
        JsonNode old = read(getAs(f.teacherToken(), "/api/classrooms/" + f.classroomId() + "/subscriptions?month=2020-01").andExpect(status().isOk()));
        assertThat(old.get("rows")).isEmpty();
    }

    @Test
    void otherTeachersStudentsAndParentsCannotManagePayments() throws Exception {
        Fixture f = createFixture();
        Map<String, Object> body = Map.of("classroomId", f.classroomId(), "month", MONTH,
                "entries", List.of(Map.of("studentId", f.student().id(), "paid", true)));

        getAs(f.otherTeacherToken(), "/api/classrooms/" + f.classroomId() + "/subscriptions?month=" + MONTH).andExpect(status().isForbidden());
        putJson(f.otherTeacherToken(), "/api/subscriptions", body).andExpect(status().isForbidden());
        putJson(f.studentToken(), "/api/subscriptions", body).andExpect(status().isForbidden());
        putJson(f.parentToken(), "/api/subscriptions", body).andExpect(status().isForbidden());
        getAs(f.parentToken(), "/api/classrooms/" + f.classroomId() + "/subscriptions?month=" + MONTH).andExpect(status().isForbidden());
    }

    @Test
    void studentOutsideTheClassroomIs400() throws Exception {
        Fixture f = createFixture();
        putJson(f.teacherToken(), "/api/subscriptions",
                Map.of("classroomId", f.classroomId(), "month", MONTH, "entries", List.of(Map.of("studentId", f.otherStudent().id(), "paid", true))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void parentSeesOnlyTheirOwnChildSubscription() throws Exception {
        Fixture f = createFixture();
        setPaid(f, f.student().id(), true);

        var mine = read(getAs(f.parentToken(), "/api/students/" + f.student().id() + "/subscription?month=" + MONTH).andExpect(status().isOk()));
        assertThat(mine.get("paid").asBoolean()).isTrue();
        assertThat(mine.get("amount").decimalValue()).isEqualByComparingTo("200");

        getAs(f.parentToken(), "/api/students/" + f.otherStudent().id() + "/subscription?month=" + MONTH).andExpect(status().isForbidden());
        getAs(f.studentToken(), "/api/students/" + f.student().id() + "/subscription?month=" + MONTH).andExpect(status().isOk());
        getAs(f.studentToken(), "/api/students/" + f.otherStudent().id() + "/subscription?month=" + MONTH).andExpect(status().isForbidden());
    }

    @Test
    void invalidMonthIs400() throws Exception {
        Fixture f = createFixture();
        getAs(f.teacherToken(), "/api/classrooms/" + f.classroomId() + "/subscriptions?month=2026-13").andExpect(status().isBadRequest());
        putJson(f.teacherToken(), "/api/subscriptions",
                Map.of("classroomId", f.classroomId(), "month", "december", "entries", List.of(Map.of("studentId", f.student().id(), "paid", true))))
                .andExpect(status().isBadRequest());
    }
}
