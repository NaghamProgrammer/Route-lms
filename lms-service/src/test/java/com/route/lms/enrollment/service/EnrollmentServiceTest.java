package com.route.lms.enrollment.service;

import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.exception.ApiException;
import com.route.lms.course.entity.Course;
import com.route.lms.course.repository.LessonRepository;
import com.route.lms.enrollment.dto.EnrollmentResponse;
import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;
import com.route.lms.enrollment.event.EnrollmentConfirmedEvent;
import com.route.lms.enrollment.repository.EnrollmentRepository;
import com.route.lms.enrollment.repository.LessonProgressRepository;
import com.route.lms.security.AuthUser;
import com.route.lms.user.entity.Role;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceTest {

    private static final Long STUDENT_ID = 10L;
    private static final Long COHORT_ID = 20L;

    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private CohortRepository cohortRepository;
    @Mock private UserRepository userRepository;
    @Mock private LessonRepository lessonRepository;
    @Mock private LessonProgressRepository lessonProgressRepository;
    @Mock private ApplicationEventPublisher eventPublisher;

    @InjectMocks private EnrollmentService enrollmentService;

    private final AuthUser studentUser = new AuthUser(STUDENT_ID, "student@test.com", "Student One", Role.STUDENT);
    private Course course;
    private Cohort cohort;

    @BeforeEach
    void setUp() {
        User instructor = new User();
        instructor.setId(1L);

        course = new Course();
        course.setId(5L);
        course.setTitle("Java Fundamentals");
        course.setInstructor(instructor);

        cohort = new Cohort();
        cohort.setId(COHORT_ID);
        cohort.setCourse(course);
        cohort.setName("Java - Cohort 1");
        cohort.setCapacity(2);
        cohort.setStatus(CohortStatus.OPEN);

        // Every test starts from an existing, OPEN cohort
        when(cohortRepository.findWithCourseById(COHORT_ID)).thenReturn(Optional.of(cohort));
    }

    @Test
    @DisplayName("rule 1: a cohort that is not OPEN gives 409 COHORT_NOT_OPEN, and nothing else is checked")
    void rule1_cohortNotOpen() {
        cohort.setStatus(CohortStatus.IN_PROGRESS);

        assertRejectedWith(409, "COHORT_NOT_OPEN");

        verifyNoInteractions(enrollmentRepository, userRepository, eventPublisher);
    }

    @Test
    @DisplayName("rule 2: a student who is already enrolled gives 409 ALREADY_ENROLLED")
    void rule2_alreadyEnrolled() {
        when(enrollmentRepository.existsByStudentIdAndCohortId(STUDENT_ID, COHORT_ID)).thenReturn(true);

        assertRejectedWith(409, "ALREADY_ENROLLED");

        verify(enrollmentRepository, never()).countByCohortIdAndStatus(any(), any());
        verify(enrollmentRepository, never()).save(any());
    }

    @Test
    @DisplayName("rule 3: a missing prerequisite gives 422 PREREQUISITE_NOT_MET")
    void rule3_prerequisiteNotMet() {
        Course prerequisite = new Course();
        prerequisite.setId(4L);
        prerequisite.setTitle("Intro to Programming");
        course.setPrerequisite(prerequisite);
        when(enrollmentRepository.existsByStudentIdAndCohortId(STUDENT_ID, COHORT_ID)).thenReturn(false);
        when(enrollmentRepository.existsByStudent_IdAndStatusAndCohort_Course_Id(
                STUDENT_ID, EnrollmentStatus.PASSED, 4L)).thenReturn(false);

        assertRejectedWith(422, "PREREQUISITE_NOT_MET");

        verify(enrollmentRepository, never()).countByCohortIdAndStatus(any(), any());
        verify(enrollmentRepository, never()).save(any());
    }

    @Test
    @DisplayName("rule 4: a cohort with no free seat gives 409 COHORT_FULL")
    void rule4_cohortFull() {
        when(enrollmentRepository.existsByStudentIdAndCohortId(STUDENT_ID, COHORT_ID)).thenReturn(false);
        when(enrollmentRepository.countByCohortIdAndStatus(COHORT_ID, EnrollmentStatus.ACTIVE)).thenReturn(2L);

        assertRejectedWith(409, "COHORT_FULL");

        verify(enrollmentRepository, never()).save(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    @DisplayName("success: all rules pass, the enrollment is saved and an EnrollmentConfirmed event is published")
    void success() {
        Course prerequisite = new Course();
        prerequisite.setId(4L);
        course.setPrerequisite(prerequisite);
        User student = new User();
        student.setId(STUDENT_ID);
        student.setFullName("Student One");

        when(enrollmentRepository.existsByStudentIdAndCohortId(STUDENT_ID, COHORT_ID)).thenReturn(false);
        when(enrollmentRepository.existsByStudent_IdAndStatusAndCohort_Course_Id(
                STUDENT_ID, EnrollmentStatus.PASSED, 4L)).thenReturn(true);
        when(enrollmentRepository.countByCohortIdAndStatus(COHORT_ID, EnrollmentStatus.ACTIVE)).thenReturn(1L);
        when(userRepository.findById(STUDENT_ID)).thenReturn(Optional.of(student));
        when(enrollmentRepository.save(any(Enrollment.class))).thenAnswer(invocation -> {
            Enrollment saved = invocation.getArgument(0);
            saved.setId(100L);
            return saved;
        });

        EnrollmentResponse response = enrollmentService.enroll(COHORT_ID, studentUser);

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.status()).isEqualTo(EnrollmentStatus.ACTIVE);
        assertThat(response.cohortName()).isEqualTo("Java - Cohort 1");
        assertThat(response.progressPercent()).isZero();

        ArgumentCaptor<EnrollmentConfirmedEvent> event = ArgumentCaptor.forClass(EnrollmentConfirmedEvent.class);
        verify(eventPublisher).publishEvent(event.capture());
        assertThat(event.getValue().enrollmentId()).isEqualTo(100L);
        assertThat(event.getValue().studentId()).isEqualTo(STUDENT_ID);
        assertThat(event.getValue().studentName()).isEqualTo("Student One");
        assertThat(event.getValue().cohortName()).isEqualTo("Java - Cohort 1");
        assertThat(event.getValue().courseTitle()).isEqualTo("Java Fundamentals");
    }

    private void assertRejectedWith(int expectedStatus, String expectedCode) {
        assertThatThrownBy(() -> enrollmentService.enroll(COHORT_ID, studentUser))
                .isInstanceOfSatisfying(ApiException.class, ex -> {
                    assertThat(ex.getStatus().value()).isEqualTo(expectedStatus);
                    assertThat(ex.getCode()).isEqualTo(expectedCode);
                });
    }
}