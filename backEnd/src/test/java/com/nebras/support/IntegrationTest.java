package com.nebras.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

/**
 * أساس اختبارات التكامل: تطبيق كامل + PostgreSQL حقيقي.
 * تعمل على قاعدة منفصلة اسمها nebras_test (لا تلمس قاعدة التطوير). أنشئها مرة واحدة:
 *   docker compose exec db psql -U nebras -c "CREATE DATABASE nebras_test;"
 * ولتغيير العنوان: متغير البيئة TEST_DB_URL (والمستخدم TEST_DB_USER وكلمة السر TEST_DB_PASSWORD).
 * كل اختبار ينشئ مستخدميه ببريد فريد، فلا يتعارض مع ما سبقه.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class IntegrationTest {
    protected static final String ADMIN_EMAIL = "admin@nebras.local";
    protected static final String ADMIN_PASSWORD = "AdminPass123";
    protected static final String PASSWORD = "password123";

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> env("TEST_DB_URL", "jdbc:postgresql://localhost:5432/nebras_test"));
        registry.add("spring.datasource.username", () -> env("TEST_DB_USER", "nebras"));
        registry.add("spring.datasource.password", () -> env("TEST_DB_PASSWORD", "nebras"));
        registry.add("nebras.jwt.secret", () -> "test-secret-test-secret-test-secret-123456");
        registry.add("nebras.admin.password", () -> ADMIN_PASSWORD);
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper json;

    public record TestUser(long id, String email) {}

    /** فصل لمعلم، وطالب فيه مع ولي أمره، وفصل آخر لمعلم آخر فيه طالب وولي أمر آخرين. */
    public record Fixture(
            String adminToken,
            TestUser teacher, String teacherToken,
            TestUser otherTeacher, String otherTeacherToken,
            long classroomId, long otherClassroomId,
            TestUser student, String studentToken,
            TestUser otherStudent, String otherStudentToken,
            TestUser parent, String parentToken,
            String otherParentToken) {}

    protected static String bearer(String token) {
        return "Bearer " + token;
    }

    protected String login(String email, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk()).andReturn();
        return read(result).get("token").asText();
    }

    protected String adminToken() throws Exception {
        return login(ADMIN_EMAIL, ADMIN_PASSWORD);
    }

    protected ResultActions getAs(String token, String url) throws Exception {
        return mvc.perform(get(url).header("Authorization", bearer(token)));
    }

    protected ResultActions postJson(String token, String url, Object body) throws Exception {
        return mvc.perform(post(url).header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    protected ResultActions deleteAs(String token, String url) throws Exception {
        return mvc.perform(delete(url).header("Authorization", bearer(token)));
    }

    protected ResultActions putJson(String token, String url, Object body) throws Exception {
        return mvc.perform(put(url).header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    protected JsonNode read(ResultActions actions) throws Exception {
        return read(actions.andReturn());
    }

    protected JsonNode read(MvcResult result) throws Exception {
        return json.readTree(result.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
    }

    protected TestUser createUser(String adminToken, String role) throws Exception {
        String email = role.toLowerCase() + "-" + UUID.randomUUID() + "@test.local";
        ResultActions created = postJson(adminToken, "/api/admin/users",
                Map.of("role", role, "fullName", "Test " + role, "email", email, "password", PASSWORD));
        created.andExpect(status().isCreated());
        return new TestUser(read(created).get("id").asLong(), email);
    }

    protected long createClassroom(String adminToken, long teacherId) throws Exception {
        ResultActions created = postJson(adminToken, "/api/admin/classrooms",
                Map.of("name", "Class " + UUID.randomUUID(), "teacherId", teacherId));
        created.andExpect(status().isCreated());
        return read(created).get("id").asLong();
    }

    protected void addStudent(String adminToken, long classroomId, long studentId) throws Exception {
        postJson(adminToken, "/api/admin/classrooms/" + classroomId + "/students", Map.of("studentId", studentId))
                .andExpect(status().isCreated());
    }

    protected void linkParent(String adminToken, long parentId, long studentId) throws Exception {
        postJson(adminToken, "/api/admin/parent-links", Map.of("parentId", parentId, "studentId", studentId))
                .andExpect(status().isCreated());
    }

    protected Fixture createFixture() throws Exception {
        String admin = adminToken();
        TestUser teacher = createUser(admin, "TEACHER");
        TestUser otherTeacher = createUser(admin, "TEACHER");
        TestUser student = createUser(admin, "STUDENT");
        TestUser otherStudent = createUser(admin, "STUDENT");
        TestUser parent = createUser(admin, "PARENT");
        TestUser otherParent = createUser(admin, "PARENT");

        long classroom = createClassroom(admin, teacher.id());
        long otherClassroom = createClassroom(admin, otherTeacher.id());
        addStudent(admin, classroom, student.id());
        addStudent(admin, otherClassroom, otherStudent.id());
        linkParent(admin, parent.id(), student.id());
        linkParent(admin, otherParent.id(), otherStudent.id());

        return new Fixture(admin,
                teacher, login(teacher.email(), PASSWORD),
                otherTeacher, login(otherTeacher.email(), PASSWORD),
                classroom, otherClassroom,
                student, login(student.email(), PASSWORD),
                otherStudent, login(otherStudent.email(), PASSWORD),
                parent, login(parent.email(), PASSWORD),
                login(otherParent.email(), PASSWORD));
    }

    protected static List<Map<String, Object>> oneRecord(long studentId, String status) {
        return List.of(Map.of("studentId", studentId, "status", status));
    }
}
