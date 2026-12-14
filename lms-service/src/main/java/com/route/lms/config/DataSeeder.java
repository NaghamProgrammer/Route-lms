package com.route.lms.config;

import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseLevel;
import com.route.lms.course.entity.CourseStatus;
import com.route.lms.course.entity.Lesson;
import com.route.lms.course.entity.Tag;
import com.route.lms.course.repository.CourseRepository;
import com.route.lms.course.repository.TagRepository;
import com.route.lms.user.entity.Role;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DataSeeder {

    private static final String SEED_PASSWORD = "Password1";

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final TagRepository tagRepository;
    private final CohortRepository cohortRepository;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate transactionTemplate;

    @PostConstruct
    public void seed() {
        if (userRepository.count() > 0) {
            log.info("Seed skipped: data already exists");
            return;
        }

        // One transaction: if anything fails, nothing is saved
        transactionTemplate.executeWithoutResult(status -> {
            createUser("Admin User", "admin@route.com", Role.ADMIN, "01000000001");
            User instructor1 = createUser("Ahmed Instructor", "instructor1@route.com", Role.INSTRUCTOR, "01000000002");
            User instructor2 = createUser("Sara Instructor", "instructor2@route.com", Role.INSTRUCTOR, "01000000003");

            for (int i = 1; i <= 5; i++) {
                createUser("Student " + i, "student" + i + "@route.com", Role.STUDENT, "0101000000" + i);
            }

            Tag java = tagRepository.save(new Tag("java"));
            Tag spring = tagRepository.save(new Tag("spring"));
            Tag database = tagRepository.save(new Tag("database"));

            Course javaCourse = createCourse(
                    "Java Fundamentals",
                    "Learn the core of Java: syntax, classes, collections and exceptions.",
                    CourseLevel.BEGINNER, instructor1, null, List.of(java),
                    List.of("Variables and Types", "Control Flow", "Classes and Objects", "Collections"));

            createCourse(
                    "Spring Boot Essentials",
                    "Build REST APIs with Spring Boot, from controllers to security.",
                    CourseLevel.INTERMEDIATE, instructor1, javaCourse, List.of(java, spring),
                    List.of("Your First Spring Boot App", "REST Controllers", "Spring Data JPA"));

            createCourse(
                    "SQL and Oracle Basics",
                    "Design tables and write queries on Oracle Database.",
                    CourseLevel.BEGINNER, instructor2, null, List.of(database),
                    List.of("Creating Tables", "Querying Data", "Joins and Constraints"));

            Cohort cohort = new Cohort();
            cohort.setCourse(javaCourse);
            cohort.setName("Java Fundamentals - Cohort 1");
            cohort.setStartDate(LocalDate.now().plusWeeks(2));
            cohort.setEndDate(LocalDate.now().plusWeeks(10));
            cohort.setCapacity(30);
            cohortRepository.save(cohort);
        });

        log.info("Seed data created (all seeded users share the password '{}')", SEED_PASSWORD);
    }

    private User createUser(String fullName, String email, Role role, String phone) {
        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(SEED_PASSWORD));
        user.setPhone(phone);
        user.setRole(role);
        return userRepository.save(user);
    }

    private Course createCourse(String title, String description, CourseLevel level, User instructor,
                                Course prerequisite, List<Tag> tags, List<String> lessonTitles) {
        Course course = new Course();
        course.setTitle(title);
        course.setDescription(description);
        course.setLevel(level);
        course.setStatus(CourseStatus.PUBLISHED);
        course.setInstructor(instructor);
        course.setPrerequisite(prerequisite);
        course.getTags().addAll(tags);

        for (int i = 0; i < lessonTitles.size(); i++) {
            Lesson lesson = new Lesson();
            lesson.setCourse(course);
            lesson.setTitle(lessonTitles.get(i));
            lesson.setContent("This lesson covers: " + lessonTitles.get(i) + ". "
                    + "Read the material, try the examples, then mark the lesson as complete.");
            lesson.setOrderIndex(i + 1);
            lesson.setDurationMinutes(20 + i * 5);
            course.getLessons().add(lesson);
        }
        return courseRepository.save(course);
    }
}