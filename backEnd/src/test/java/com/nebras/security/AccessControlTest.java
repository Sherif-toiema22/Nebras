package com.nebras.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.nebras.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** من يرى ماذا: كل اختبار هنا يحمي بيانات طفل أو فصل من شخص لا يحق له. */
class AccessControlTest extends IntegrationTest {
    private Fixture f;

    @BeforeAll
    void setUp() throws Exception {
        f = createFixture();
    }

    @Test
    void requestWithoutTokenIs401() throws Exception {
        mvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
    }

    @Test
    void garbageTokenIs401() throws Exception {
        getAs("not-a-real-token", "/api/notifications").andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordIs401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody-" + System.nanoTime() + "@test.local\",\"password\":\"x\"}"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- المعلم ----------

    @Test
    void teacherCannotCreateUsers() throws Exception {
        postJson(f.teacherToken(), "/api/admin/users",
                Map.of("role", "STUDENT", "fullName", "x", "email", "x@test.local", "password", PASSWORD))
                .andExpect(status().isForbidden());
    }

    @Test
    void teacherListsOnlyOwnClassrooms() throws Exception {
        JsonNode list = read(getAs(f.teacherToken(), "/api/classrooms").andExpect(status().isOk()));
        assertThat(list).hasSize(1);
        assertThat(list.get(0).get("id").asLong()).isEqualTo(f.classroomId());
    }

    @Test
    void teacherReadsOwnStudentButNotOtherTeachersStudent() throws Exception {
        getAs(f.teacherToken(), "/api/students/" + f.student().id() + "/attendance").andExpect(status().isOk());
        getAs(f.teacherToken(), "/api/students/" + f.otherStudent().id() + "/attendance").andExpect(status().isForbidden());
    }

    @Test
    void otherTeacherCannotOpenClassroomSheet() throws Exception {
        getAs(f.otherTeacherToken(), "/api/classrooms/" + f.classroomId() + "/attendance?day=2026-11-01")
                .andExpect(status().isForbidden());
    }

    @Test
    void otherTeacherCannotSaveAttendance() throws Exception {
        postJson(f.otherTeacherToken(), "/api/attendance",
                Map.of("classroomId", f.classroomId(), "day", "2026-11-01", "records", oneRecord(f.student().id(), "ABSENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void teacherCannotSaveAStudentFromAnotherClassroom() throws Exception {
        postJson(f.teacherToken(), "/api/attendance",
                Map.of("classroomId", f.classroomId(), "day", "2026-11-01", "records", oneRecord(f.otherStudent().id(), "ABSENT")))
                .andExpect(status().isBadRequest());
    }

    // ---------- الطالب وولي الأمر ----------

    @Test
    void studentCannotSaveAttendance() throws Exception {
        postJson(f.studentToken(), "/api/attendance",
                Map.of("classroomId", f.classroomId(), "day", "2026-11-01", "records", oneRecord(f.student().id(), "PRESENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentReadsOnlyOwnAttendance() throws Exception {
        getAs(f.studentToken(), "/api/students/" + f.student().id() + "/attendance").andExpect(status().isOk());
        getAs(f.studentToken(), "/api/students/" + f.otherStudent().id() + "/attendance").andExpect(status().isForbidden());
    }

    @Test
    void parentReadsOnlyOwnChild() throws Exception {
        getAs(f.parentToken(), "/api/students/" + f.student().id() + "/attendance").andExpect(status().isOk());
        getAs(f.parentToken(), "/api/students/" + f.otherStudent().id() + "/attendance").andExpect(status().isForbidden());
    }

    @Test
    void parentChildrenListContainsOnlyOwnChildren() throws Exception {
        JsonNode children = read(getAs(f.parentToken(), "/api/parent/children").andExpect(status().isOk()));
        assertThat(children).hasSize(1);
        assertThat(children.get(0).get("id").asLong()).isEqualTo(f.student().id());
    }

    @Test
    void parentCannotUseAdminOrClassroomEndpoints() throws Exception {
        getAs(f.parentToken(), "/api/admin/users?role=STUDENT").andExpect(status().isForbidden());
        getAs(f.parentToken(), "/api/classrooms").andExpect(status().isForbidden());
    }

    @Test
    void childrenEndpointIsParentsOnly() throws Exception {
        getAs(f.teacherToken(), "/api/parent/children").andExpect(status().isForbidden());
    }

    // ---------- المدير ----------

    @Test
    void userListNeverExposesPasswordData() throws Exception {
        String body = getAs(f.adminToken(), "/api/admin/users?role=STUDENT").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(body.toLowerCase()).doesNotContain("password");
    }

    @Test
    void duplicateEmailIs409() throws Exception {
        Map<String, String> user = Map.of("role", "STUDENT", "fullName", "Dup", "email",
                "dup-" + System.nanoTime() + "@test.local", "password", PASSWORD);
        postJson(f.adminToken(), "/api/admin/users", user).andExpect(status().isCreated());
        postJson(f.adminToken(), "/api/admin/users", user).andExpect(status().isConflict());
    }

    @Test
    void shortPasswordIs400() throws Exception {
        postJson(f.adminToken(), "/api/admin/users",
                Map.of("role", "STUDENT", "fullName", "Short", "email", "short-" + System.nanoTime() + "@test.local", "password", "123"))
                .andExpect(status().isBadRequest());
    }
}
