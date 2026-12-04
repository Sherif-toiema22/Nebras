package com.nebras.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.nebras.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** تعديل وتعطيل وحذف المستخدمين والفصول وروابط أولياء الأمور. */
class AdminManagementTest extends IntegrationTest {

    private int loginStatus(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", email, "password", password))))
                .andReturn().getResponse().getStatus();
    }

    private long adminId(String adminToken) throws Exception {
        for (JsonNode u : read(getAs(adminToken, "/api/admin/users?role=ADMIN"))) {
            if (ADMIN_EMAIL.equals(u.get("email").asText())) return u.get("id").asLong();
        }
        throw new IllegalStateException("admin not found");
    }

    private boolean listed(String adminToken, String role, long id) throws Exception {
        for (JsonNode u : read(getAs(adminToken, "/api/admin/users?role=" + role))) {
            if (u.get("id").asLong() == id) return true;
        }
        return false;
    }

    // ---------- المستخدمون ----------

    @Test
    void updateChangesNameEmailAndPhoneButNotTheRole() throws Exception {
        String admin = adminToken();
        var student = createUser(admin, "STUDENT");
        String newEmail = "renamed-" + System.nanoTime() + "@test.local";

        JsonNode updated = read(putJson(admin, "/api/admin/users/" + student.id(),
                Map.of("fullName", "New Name", "email", newEmail, "phone", "01000000000")).andExpect(status().isOk()));

        assertThat(updated.get("fullName").asText()).isEqualTo("New Name");
        assertThat(updated.get("email").asText()).isEqualTo(newEmail);
        assertThat(updated.get("role").asText()).isEqualTo("STUDENT");
        assertThat(loginStatus(newEmail, PASSWORD)).isEqualTo(200);
        assertThat(loginStatus(student.email(), PASSWORD)).isEqualTo(401);
    }

    @Test
    void updateToAnEmailThatBelongsToSomeoneElseIs409() throws Exception {
        String admin = adminToken();
        var first = createUser(admin, "STUDENT");
        var second = createUser(admin, "STUDENT");
        putJson(admin, "/api/admin/users/" + second.id(),
                Map.of("fullName", "X", "email", first.email())).andExpect(status().isConflict());
    }

    @Test
    void keepingTheSameEmailIsNotAConflict() throws Exception {
        String admin = adminToken();
        var student = createUser(admin, "STUDENT");
        putJson(admin, "/api/admin/users/" + student.id(),
                Map.of("fullName", "Same Email", "email", student.email())).andExpect(status().isOk());
    }

    @Test
    void passwordResetWorksAndTheOldPasswordStopsWorking() throws Exception {
        String admin = adminToken();
        var user = createUser(admin, "PARENT");

        putJson(admin, "/api/admin/users/" + user.id() + "/password", Map.of("password", "brandNewPass9"))
                .andExpect(status().isNoContent());

        assertThat(loginStatus(user.email(), "brandNewPass9")).isEqualTo(200);
        assertThat(loginStatus(user.email(), PASSWORD)).isEqualTo(401);
    }

    @Test
    void shortResetPasswordIs400() throws Exception {
        String admin = adminToken();
        var user = createUser(admin, "PARENT");
        putJson(admin, "/api/admin/users/" + user.id() + "/password", Map.of("password", "123")).andExpect(status().isBadRequest());
    }

    @Test
    void deactivatedUserLosesAccessImmediatelyEvenWithAnOldToken() throws Exception {
        String admin = adminToken();
        var user = createUser(admin, "TEACHER");
        String token = login(user.email(), PASSWORD);
        getAs(token, "/api/classrooms").andExpect(status().isOk());

        putJson(admin, "/api/admin/users/" + user.id() + "/active", Map.of("active", false)).andExpect(status().isOk());

        getAs(token, "/api/classrooms").andExpect(status().isUnauthorized());
        assertThat(loginStatus(user.email(), PASSWORD)).isEqualTo(401);

        putJson(admin, "/api/admin/users/" + user.id() + "/active", Map.of("active", true)).andExpect(status().isOk());
        getAs(token, "/api/classrooms").andExpect(status().isOk());
        assertThat(loginStatus(user.email(), PASSWORD)).isEqualTo(200);
    }

    @Test
    void adminCannotDeactivateOrDeleteOwnAccount() throws Exception {
        String admin = adminToken();
        long id = adminId(admin);
        putJson(admin, "/api/admin/users/" + id + "/active", Map.of("active", false)).andExpect(status().isBadRequest());
        deleteAs(admin, "/api/admin/users/" + id).andExpect(status().isBadRequest());
    }

    @Test
    void anAdminAccountCannotBeDeleted() throws Exception {
        String admin = adminToken();
        var otherAdmin = createUser(admin, "ADMIN");
        deleteAs(admin, "/api/admin/users/" + otherAdmin.id()).andExpect(status().isBadRequest());
    }

    @Test
    void unusedStudentCanBeDeleted() throws Exception {
        String admin = adminToken();
        var student = createUser(admin, "STUDENT");

        deleteAs(admin, "/api/admin/users/" + student.id()).andExpect(status().isNoContent());

        assertThat(listed(admin, "STUDENT", student.id())).isFalse();
        assertThat(loginStatus(student.email(), PASSWORD)).isEqualTo(401);
    }

    @Test
    void studentWithAttendanceCannotBeDeletedAndRemainsIntact() throws Exception {
        Fixture f = createFixture();
        postJson(f.teacherToken(), "/api/attendance",
                Map.of("classroomId", f.classroomId(), "day", "2026-11-20", "records", oneRecord(f.student().id(), "PRESENT")))
                .andExpect(status().isOk());

        deleteAs(f.adminToken(), "/api/admin/users/" + f.student().id()).andExpect(status().isConflict());

        assertThat(listed(f.adminToken(), "STUDENT", f.student().id())).isTrue();
        getAs(f.parentToken(), "/api/students/" + f.student().id() + "/attendance").andExpect(status().isOk());
    }

    @Test
    void deletingAParentRemovesTheLinkButNotTheChild() throws Exception {
        Fixture f = createFixture();

        deleteAs(f.adminToken(), "/api/admin/users/" + f.parent().id()).andExpect(status().isNoContent());

        assertThat(read(getAs(f.adminToken(), "/api/admin/students/" + f.student().id() + "/parents"))).isEmpty();
        assertThat(listed(f.adminToken(), "STUDENT", f.student().id())).isTrue();
    }

    @Test
    void teacherWithAClassroomCannotBeDeleted() throws Exception {
        Fixture f = createFixture();
        deleteAs(f.adminToken(), "/api/admin/users/" + f.teacher().id()).andExpect(status().isConflict());
    }

    @Test
    void deletingAnUnknownUserIs404() throws Exception {
        deleteAs(adminToken(), "/api/admin/users/999999999").andExpect(status().isNotFound());
    }

    // ---------- الفصول ----------

    @Test
    void classroomCanBeRenamedAndMovedToAnotherTeacher() throws Exception {
        Fixture f = createFixture();

        putJson(f.adminToken(), "/api/admin/classrooms/" + f.classroomId(),
                Map.of("name", "Renamed " + System.nanoTime(), "teacherId", f.otherTeacher().id()))
                .andExpect(status().isNoContent());

        // المعلم القديم لم يعد يراه، والجديد يراه
        assertThat(read(getAs(f.teacherToken(), "/api/classrooms"))).isEmpty();
        assertThat(read(getAs(f.otherTeacherToken(), "/api/classrooms"))).hasSize(2);
        getAs(f.teacherToken(), "/api/students/" + f.student().id() + "/attendance").andExpect(status().isForbidden());
    }

    @Test
    void classroomTeacherMustBeATeacher() throws Exception {
        Fixture f = createFixture();
        putJson(f.adminToken(), "/api/admin/classrooms/" + f.classroomId(),
                Map.of("name", "X", "teacherId", f.student().id())).andExpect(status().isBadRequest());
    }

    @Test
    void classroomWithStudentsCannotBeDeletedButAnEmptyOneCan() throws Exception {
        Fixture f = createFixture();
        deleteAs(f.adminToken(), "/api/admin/classrooms/" + f.classroomId()).andExpect(status().isConflict());

        long empty = createClassroom(f.adminToken(), f.teacher().id());
        deleteAs(f.adminToken(), "/api/admin/classrooms/" + empty).andExpect(status().isNoContent());
        deleteAs(f.adminToken(), "/api/admin/classrooms/" + empty).andExpect(status().isNotFound());
    }

    // ---------- أولياء الأمور ----------

    @Test
    void parentsOfAStudentCanBeListedAndUnlinked() throws Exception {
        Fixture f = createFixture();

        JsonNode parents = read(getAs(f.adminToken(), "/api/admin/students/" + f.student().id() + "/parents")
                .andExpect(status().isOk()));
        assertThat(parents).hasSize(1);
        assertThat(parents.get(0).get("id").asLong()).isEqualTo(f.parent().id());

        deleteAs(f.adminToken(), "/api/admin/parent-links/" + f.parent().id() + "/" + f.student().id())
                .andExpect(status().isNoContent());

        assertThat(read(getAs(f.parentToken(), "/api/parent/children"))).isEmpty();
        getAs(f.parentToken(), "/api/students/" + f.student().id() + "/attendance").andExpect(status().isForbidden());
        deleteAs(f.adminToken(), "/api/admin/parent-links/" + f.parent().id() + "/" + f.student().id())
                .andExpect(status().isNotFound());
    }

    @Test
    void adminCanSeeTheChildrenOfAParent() throws Exception {
        Fixture f = createFixture();

        JsonNode children = read(getAs(f.adminToken(), "/api/admin/parents/" + f.parent().id() + "/children").andExpect(status().isOk()));
        assertThat(children).hasSize(1);
        assertThat(children.get(0).get("id").asLong()).isEqualTo(f.student().id());

        getAs(f.adminToken(), "/api/admin/parents/" + f.student().id() + "/children").andExpect(status().isBadRequest());
        getAs(f.teacherToken(), "/api/admin/parents/" + f.parent().id() + "/children").andExpect(status().isForbidden());
    }

    // ---------- الصلاحيات ----------

    @Test
    void onlyAdminsCanManageUsersClassroomsAndLinks() throws Exception {
        Fixture f = createFixture();
        String id = String.valueOf(f.student().id());

        putJson(f.teacherToken(), "/api/admin/users/" + id, Map.of("fullName", "x", "email", "x@test.local")).andExpect(status().isForbidden());
        putJson(f.teacherToken(), "/api/admin/users/" + id + "/active", Map.of("active", false)).andExpect(status().isForbidden());
        putJson(f.parentToken(), "/api/admin/users/" + id + "/password", Map.of("password", "whatever123")).andExpect(status().isForbidden());
        deleteAs(f.teacherToken(), "/api/admin/users/" + id).andExpect(status().isForbidden());
        deleteAs(f.teacherToken(), "/api/admin/classrooms/" + f.classroomId()).andExpect(status().isForbidden());
        getAs(f.parentToken(), "/api/admin/students/" + id + "/parents").andExpect(status().isForbidden());
        deleteAs(f.studentToken(), "/api/admin/parent-links/" + f.parent().id() + "/" + id).andExpect(status().isForbidden());
    }
}
