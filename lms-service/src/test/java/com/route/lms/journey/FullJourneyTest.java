package com.route.lms.journey;

import com.jayway.jsonpath.JsonPath;
import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseLevel;
import com.route.lms.course.entity.CourseStatus;
import com.route.lms.course.entity.Lesson;
import com.route.lms.course.repository.CourseRepository;
import com.route.lms.notification.NotificationClient;
import com.route.lms.user.entity.Role;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * Needs the Oracle container from docker compose (and DB_PASSWORD set).
 * The call to notification-service is mocked.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FullJourneyTest {

    private static final String PASSWORD = "Journey123";

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private CohortRepository cohortRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;

    // The only outside call in this journey: replaced by a mock
    @MockitoBean private NotificationClient notificationClient;

    private String suffix;
    private String courseTitle;
    private String adminEmail;
    private String instructorEmail;
    private String studentEmail;
    private Long cohortId;
    private List<Long> lessonIds;

    @BeforeEach
    void arrange() {
        suffix = UUID.randomUUID().toString().substring(0, 8);
        courseTitle = "Journey Course " + suffix;
        adminEmail = "admin-" + suffix + "@journey.test";
        instructorEmail = "instructor-" + suffix + "@journey.test";
        studentEmail = "student-" + suffix + "@journey.test";

        saveUser("Journey Admin", adminEmail, Role.ADMIN);
        User instructor = saveUser("Journey Instructor", instructorEmail, Role.INSTRUCTOR);

        Course course = new Course();
        course.setTitle(courseTitle);
        course.setDescription("Course used by the journey test");
        course.setLevel(CourseLevel.BEGINNER);
        course.setStatus(CourseStatus.PUBLISHED);
        course.setInstructor(instructor);
        for (int i = 1; i <= 2; i++) {
            Lesson lesson = new Lesson();
            lesson.setCourse(course);
            lesson.setTitle("Lesson " + i);
            lesson.setContent("Content of lesson " + i);
            lesson.setOrderIndex(i);
            lesson.setDurationMinutes(10);
            course.getLessons().add(lesson);
        }
        Course savedCourse = courseRepository.save(course);
        lessonIds = savedCourse.getLessons().stream().map(Lesson::getId).toList();

        Cohort cohort = new Cohort();
        cohort.setCourse(savedCourse);
        cohort.setName("Journey Cohort " + suffix);
        cohort.setStartDate(LocalDate.now().plusDays(7));
        cohort.setEndDate(LocalDate.now().plusDays(60));
        cohort.setCapacity(5);
        cohortId = cohortRepository.save(cohort).getId();
    }

    @AfterEach
    void cleanUp() {
        // Children first, parents last (foreign keys). Each statement has exactly one ? = the course title.
        List<String> statements = List.of(
                "delete from certificates where enrollment_id in (select e.id from enrollments e "
                        + "join cohorts c on c.id = e.cohort_id join courses co on co.id = c.course_id where co.title = ?)",
                "delete from lesson_progress where enrollment_id in (select e.id from enrollments e "
                        + "join cohorts c on c.id = e.cohort_id join courses co on co.id = c.course_id where co.title = ?)",
                "delete from submissions where assignment_id in (select a.id from assignments a "
                        + "join cohorts c on c.id = a.cohort_id join courses co on co.id = c.course_id where co.title = ?)",
                "delete from assignments where cohort_id in (select c.id from cohorts c "
                        + "join courses co on co.id = c.course_id where co.title = ?)",
                "delete from enrollments where cohort_id in (select c.id from cohorts c "
                        + "join courses co on co.id = c.course_id where co.title = ?)",
                "delete from cohorts where course_id in (select id from courses where title = ?)",
                "delete from lessons where course_id in (select id from courses where title = ?)",
                "delete from courses where title = ?");
        statements.forEach(sql -> jdbcTemplate.update(sql, courseTitle));
        jdbcTemplate.update("delete from users where email like ?", "%" + suffix + "@journey.test");
    }

    @Test
    @DisplayName("register -> enroll -> complete lessons -> submit -> grade -> close cohort -> verify certificate")
    void fullJourney() throws Exception {
        // 1. A student registers
        String registered = perform(jsonPost("/api/v1/auth/register", registerBody()), null, 201);
        long studentId = number(registered, "$.id");
        assertThat(text(registered, "$.role")).isEqualTo("STUDENT");
        assertThat(registered).doesNotContain("password");

        String studentToken = login(studentEmail);
        String adminToken = login(adminEmail);
        String instructorToken = login(instructorEmail);

        // 2. ... and enrolls in the open cohort
        String enrollment = perform(post("/api/v1/cohorts/" + cohortId + "/enrollments"), studentToken, 201);
        long enrollmentId = number(enrollment, "$.id");
        assertThat(text(enrollment, "$.status")).isEqualTo("ACTIVE");
        verify(notificationClient).send(eq("ENROLLMENT_CONFIRMED"), argThat(fields ->
                Long.valueOf(studentId).equals(fields.get("userId"))
                        && courseTitle.equals(fields.get("courseTitle"))));

        // 3. Lessons cannot be completed before the cohort starts
        String tooEarly = perform(post(lessonUrl(enrollmentId, lessonIds.get(0))), studentToken, 409);
        assertThat(text(tooEarly, "$.code")).isEqualTo("COHORT_NOT_IN_PROGRESS");

        // 4. The admin starts the cohort; now the student completes the lessons
        perform(jsonPatch("/api/v1/admin/cohorts/" + cohortId + "/status", "{\"status\":\"IN_PROGRESS\"}"),
                adminToken, 200);

        String firstLesson = perform(post(lessonUrl(enrollmentId, lessonIds.get(0))), studentToken, 200);
        assertThat(number(firstLesson, "$.progressPercent")).isEqualTo(50);
        String sameLessonAgain = perform(post(lessonUrl(enrollmentId, lessonIds.get(0))), studentToken, 200);
        assertThat(number(sameLessonAgain, "$.id")).isEqualTo(number(firstLesson, "$.id"));
        String secondLesson = perform(post(lessonUrl(enrollmentId, lessonIds.get(1))), studentToken, 200);
        assertThat(number(secondLesson, "$.progressPercent")).isEqualTo(100);

        // 5. The instructor creates an assignment; the student submits it
        String assignment = perform(jsonPost("/api/v1/cohorts/" + cohortId + "/assignments",
                "{\"title\":\"Final Quiz\",\"description\":\"Answer everything\",\"maxScore\":100,"
                        + "\"dueAt\":\"2099-01-01T00:00:00\",\"latePolicy\":\"REJECT_LATE\"}"), instructorToken, 201);
        long assignmentId = number(assignment, "$.id");

        String submission = perform(jsonPost("/api/v1/assignments/" + assignmentId + "/submissions",
                "{\"content\":\"my answers\"}"), studentToken, 201);
        long submissionId = number(submission, "$.id");
        assertThat((Boolean) JsonPath.read(submission, "$.late")).isFalse();

        // 6. The instructor grades it
        String graded = perform(jsonPut("/api/v1/submissions/" + submissionId + "/grade",
                "{\"score\":90,\"feedback\":\"Great work\"}"), instructorToken, 200);
        assertThat(text(graded, "$.status")).isEqualTo("GRADED");
        assertThat(decimal(graded, "$.finalScore")).isEqualTo(90.0);
        verify(notificationClient).send(eq("SUBMISSION_GRADED"), argThat(fields ->
                Long.valueOf(studentId).equals(fields.get("userId"))));

        // 7. The admin closes the cohort: 90 is at least 60, so the student passes and gets a certificate
        String closed = perform(post("/api/v1/admin/cohorts/" + cohortId + "/close"), adminToken, 200);
        assertThat(text(closed, "$.status")).isEqualTo("COMPLETED");
        assertThat(number(closed, "$.passed")).isEqualTo(1);
        assertThat(number(closed, "$.failed")).isZero();
        assertThat(number(closed, "$.certificatesIssued")).isEqualTo(1);

        // 8. The student finds the certificate, and anyone can verify it without a token
        String certificates = perform(get("/api/v1/certificates/me"), studentToken, 200);
        String code = text(certificates, "$[0].verificationCode");
        assertThat(code).matches("[A-Z0-9]{8}");
        verify(notificationClient).send(eq("CERTIFICATE_ISSUED"), argThat(fields ->
                code.equals(fields.get("verificationCode"))));

        String verified = perform(get("/api/v1/certificates/verify/" + code), null, 200);
        assertThat(text(verified, "$.studentName")).isEqualTo("Journey Student");
        assertThat(text(verified, "$.courseTitle")).isEqualTo(courseTitle);
        assertThat(decimal(verified, "$.finalGrade")).isEqualTo(90.0);

        perform(get("/api/v1/certificates/verify/ZZZZZZZZ"), null, 404);
    }

    @Test
    @DisplayName("enrollment still succeeds when the call to notification-service fails")
    void enrollmentSucceedsWhenNotificationFails() throws Exception {
        doThrow(new IllegalStateException("notification-service is down"))
                .when(notificationClient).send(anyString(), anyMap());

        perform(jsonPost("/api/v1/auth/register", registerBody()), null, 201);
        String studentToken = login(studentEmail);

        // The enrollment is accepted even though the notification call blows up
        String enrollment = perform(post("/api/v1/cohorts/" + cohortId + "/enrollments"), studentToken, 201);
        assertThat(text(enrollment, "$.status")).isEqualTo("ACTIVE");

        // The notification was attempted (and failed) ...
        verify(notificationClient).send(eq("ENROLLMENT_CONFIRMED"), anyMap());

        // ... but the enrollment really exists
        String mine = perform(get("/api/v1/enrollments/me"), studentToken, 200);
        List<?> enrollments = JsonPath.read(mine, "$");
        assertThat(enrollments).hasSize(1);
        assertThat(text(mine, "$[0].status")).isEqualTo("ACTIVE");
    }

    // ---------- helpers ----------

    private User saveUser(String fullName, String email, Role role) {
        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(PASSWORD));
        user.setRole(role);
        return userRepository.save(user);
    }

    private String registerBody() {
        return "{\"fullName\":\"Journey Student\",\"email\":\"%s\",\"password\":\"%s\",\"phone\":\"01012345678\"}"
                .formatted(studentEmail, PASSWORD);
    }

    private String login(String email) throws Exception {
        String body = perform(jsonPost("/api/v1/auth/login",
                "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)), null, 200);
        return text(body, "$.accessToken");
    }

    private String lessonUrl(long enrollmentId, long lessonId) {
        return "/api/v1/enrollments/%d/lessons/%d/complete".formatted(enrollmentId, lessonId);
    }

    /** Sends the request and checks the status. A wrong status fails with the response body in the message. */
    private String perform(MockHttpServletRequestBuilder request, String token, int expectedStatus) throws Exception {
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        MvcResult result = mockMvc.perform(request).andReturn();
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(result.getResponse().getStatus())
                .as("%s %s answered with: %s", result.getRequest().getMethod(),
                        result.getRequest().getRequestURI(), body)
                .isEqualTo(expectedStatus);
        return body;
    }

    private static MockHttpServletRequestBuilder jsonPost(String url, String body) {
        return post(url).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static MockHttpServletRequestBuilder jsonPut(String url, String body) {
        return put(url).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static MockHttpServletRequestBuilder jsonPatch(String url, String body) {
        return patch(url).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String text(String json, String path) {
        return JsonPath.read(json, path);
    }

    private static long number(String json, String path) {
        return ((Number) JsonPath.read(json, path)).longValue();
    }

    private static double decimal(String json, String path) {
        return ((Number) JsonPath.read(json, path)).doubleValue();
    }
}