package com.route.lms.course.controller;

import com.route.lms.course.dto.CourseDetailResponse;
import com.route.lms.course.dto.CourseRequest;
import com.route.lms.course.entity.CourseLevel;
import com.route.lms.course.entity.CourseStatus;
import com.route.lms.course.service.CourseService;
import com.route.lms.security.ApiErrorWriter;
import com.route.lms.security.AuthUser;
import com.route.lms.security.JwtService;
import com.route.lms.security.RestAccessDeniedHandler;
import com.route.lms.security.RestAuthenticationEntryPoint;
import com.route.lms.security.SecurityConfig;
import com.route.lms.user.entity.Role;
import com.route.lms.user.entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CourseController.class)
@Import({SecurityConfig.class, JwtService.class, RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class, ApiErrorWriter.class})
@ActiveProfiles("test")
class CourseControllerTest {

    private static final String VALID_BODY =
            "{\"title\":\"Docker Basics\",\"description\":\"Containers\",\"level\":\"BEGINNER\",\"tags\":[\"docker\"]}";

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;

    @MockitoBean private CourseService courseService;
    // Not used by these tests: replaced so the slice does not build a real one
    @MockitoBean private AuthenticationManager authenticationManager;

    @Test
    @DisplayName("no token: 401 in the standard error shape")
    void withoutToken_returns401() throws Exception {
        mockMvc.perform(post("/api/v1/courses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("a STUDENT token cannot create a course: 403")
    void asStudent_returns403() throws Exception {
        mockMvc.perform(post("/api/v1/courses")
                        .header("Authorization", "Bearer " + tokenFor(Role.STUDENT))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    @DisplayName("invalid input: 400 with a field error for each bad field")
    void invalidBody_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/courses")
                        .header("Authorization", "Bearer " + tokenFor(Role.INSTRUCTOR))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"ab\",\"description\":\"\",\"level\":null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.title").exists())
                .andExpect(jsonPath("$.fieldErrors.description").exists())
                .andExpect(jsonPath("$.fieldErrors.level").exists());
    }

    @Test
    @DisplayName("an INSTRUCTOR with a valid body gets 201")
    void asInstructor_returns201() throws Exception {
        when(courseService.create(any(CourseRequest.class), any(AuthUser.class))).thenReturn(
                new CourseDetailResponse(1L, "Docker Basics", "Containers", CourseLevel.BEGINNER,
                        CourseStatus.DRAFT, 7L, "Test INSTRUCTOR", List.of("docker"), List.of(),
                        LocalDateTime.now(), LocalDateTime.now()));

        mockMvc.perform(post("/api/v1/courses")
                        .header("Authorization", "Bearer " + tokenFor(Role.INSTRUCTOR))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Docker Basics"))
                .andExpect(jsonPath("$.status").value("DRAFT"));
    }

    private String tokenFor(Role role) {
        User user = new User();
        user.setId(7L);
        user.setEmail(role.name().toLowerCase() + "@test.com");
        user.setFullName("Test " + role.name());
        user.setRole(role);
        return jwtService.generateToken(user);
    }
}