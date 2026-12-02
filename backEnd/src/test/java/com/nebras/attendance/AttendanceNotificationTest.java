package com.nebras.attendance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nebras.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** قواعد الإشعار: غياب جديد يُشعِر مرة واحدة، والتأخير والحضور لا يُشعِران. */
class AttendanceNotificationTest extends IntegrationTest {

    private int save(Fixture f, String day, String state) throws Exception {
        return read(postJson(f.teacherToken(), "/api/attendance",
                Map.of("classroomId", f.classroomId(), "day", day, "records", oneRecord(f.student().id(), state)))
                .andExpect(status().isOk())).get("parentsNotified").asInt();
    }

    @Test
    void newAbsenceNotifiesParentOnlyOnce() throws Exception {
        Fixture f = createFixture();

        assertThat(save(f, "2026-11-02", "ABSENT")).isEqualTo(1);
        assertThat(save(f, "2026-11-02", "ABSENT")).isZero();

        assertThat(read(getAs(f.parentToken(), "/api/notifications").andExpect(status().isOk()))).hasSize(1);
    }

    @Test
    void lateAndPresentDoNotNotify() throws Exception {
        Fixture f = createFixture();

        assertThat(save(f, "2026-11-03", "LATE")).isZero();
        assertThat(save(f, "2026-11-04", "PRESENT")).isZero();

        assertThat(read(getAs(f.parentToken(), "/api/notifications"))).isEmpty();
    }

    @Test
    void attendanceHistoryAndPercentAreCalculated() throws Exception {
        Fixture f = createFixture();
        save(f, "2026-11-05", "PRESENT");
        save(f, "2026-11-06", "ABSENT");

        var result = read(getAs(f.parentToken(), "/api/students/" + f.student().id() + "/attendance").andExpect(status().isOk()));
        assertThat(result.get("total").asInt()).isEqualTo(2);
        assertThat(result.get("attendancePercent").asInt()).isEqualTo(50);
        assertThat(result.get("records")).hasSize(2);
    }

    @Test
    void classroomSheetListsStudentsWithTheirStatusForTheDay() throws Exception {
        Fixture f = createFixture();
        save(f, "2026-11-07", "LATE");

        var sheet = read(getAs(f.teacherToken(), "/api/classrooms/" + f.classroomId() + "/attendance?day=2026-11-07")
                .andExpect(status().isOk()));
        assertThat(sheet).hasSize(1);
        assertThat(sheet.get(0).get("studentId").asLong()).isEqualTo(f.student().id());
        assertThat(sheet.get(0).get("status").asText()).isEqualTo("LATE");
    }

    @Test
    void emptyRecordsIs400() throws Exception {
        Fixture f = createFixture();
        postJson(f.teacherToken(), "/api/attendance",
                Map.of("classroomId", f.classroomId(), "day", "2026-11-08", "records", java.util.List.of()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void onlyTheOwnerCanMarkANotificationRead() throws Exception {
        Fixture f = createFixture();
        save(f, "2026-11-09", "ABSENT");
        long id = read(getAs(f.parentToken(), "/api/notifications")).get(0).get("id").asLong();

        // ولي أمر آخر يحاول: لا يغيّر شيئًا
        postJson(f.otherParentToken(), "/api/notifications/" + id + "/read", Map.of());
        assertThat(read(getAs(f.parentToken(), "/api/notifications")).get(0).get("read").asBoolean()).isFalse();

        postJson(f.parentToken(), "/api/notifications/" + id + "/read", Map.of()).andExpect(status().isOk());
        assertThat(read(getAs(f.parentToken(), "/api/notifications")).get(0).get("read").asBoolean()).isTrue();
    }
}
