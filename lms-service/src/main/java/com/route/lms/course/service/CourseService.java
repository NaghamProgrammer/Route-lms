package com.route.lms.course.service;

import com.route.lms.common.dto.PageResponse;
import com.route.lms.common.exception.ApiException;
import com.route.lms.config.CacheConfig;
import com.route.lms.course.dto.CourseDetailResponse;
import com.route.lms.course.dto.CourseRequest;
import com.route.lms.course.dto.CourseSummaryResponse;
import com.route.lms.course.dto.LessonRequest;
import com.route.lms.course.dto.LessonResponse;
import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseLevel;
import com.route.lms.course.entity.CourseStatus;
import com.route.lms.course.entity.Lesson;
import com.route.lms.course.entity.Tag;
import com.route.lms.course.repository.CourseRepository;
import com.route.lms.course.repository.LessonRepository;
import com.route.lms.course.repository.TagRepository;
import com.route.lms.security.AuthUser;
import com.route.lms.user.entity.Role;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CourseService {

    private static final int MAX_PAGE_SIZE = 50;

    private final CourseRepository courseRepository;
    private final LessonRepository lessonRepository;
    private final TagRepository tagRepository;
    private final UserRepository userRepository;
    private final CourseDetailsProvider detailsProvider;

    @Transactional
    public CourseDetailResponse create(CourseRequest request, AuthUser currentUser) {
        String title = request.title().trim();
        if (courseRepository.existsByTitleIgnoreCase(title)) {
            throw new ApiException(HttpStatus.CONFLICT, "COURSE_TITLE_EXISTS", "A course with this title already exists");
        }
        Course course = new Course();
        course.setInstructor(resolveInstructor(request, currentUser));
        applyRequest(course, request);
        Course saved = courseRepository.save(course);
        log.info("Course created: id={} by user={}", saved.getId(), currentUser.id());
        return CourseDetailResponse.from(saved);
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.COURSES_CACHE, key = "#id")
    public CourseDetailResponse update(Long id, CourseRequest request, AuthUser currentUser) {
        Course course = findManagedCourse(id, currentUser);
        if (course.getStatus() == CourseStatus.ARCHIVED) {
            throw new ApiException(HttpStatus.CONFLICT, "COURSE_ARCHIVED", "An archived course cannot be updated");
        }
        if (courseRepository.existsByTitleIgnoreCaseAndIdNot(request.title().trim(), id)) {
            throw new ApiException(HttpStatus.CONFLICT, "COURSE_TITLE_EXISTS", "A course with this title already exists");
        }
        applyRequest(course, request);
        log.info("Course updated: id={} by user={}", id, currentUser.id());
        return CourseDetailResponse.from(courseRepository.saveAndFlush(course));
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.COURSES_CACHE, key = "#id")
    public LessonResponse addLesson(Long id, LessonRequest request, AuthUser currentUser) {
        Course course = findManagedCourse(id, currentUser);
        if (lessonRepository.existsByCourseIdAndOrderIndex(id, request.orderIndex())) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_ORDER_INDEX",
                    "This course already has a lesson with orderIndex " + request.orderIndex());
        }
        Lesson lesson = new Lesson();
        lesson.setCourse(course);
        lesson.setTitle(request.title().trim());
        lesson.setContent(request.content());
        lesson.setOrderIndex(request.orderIndex());
        lesson.setDurationMinutes(request.durationMinutes());
        Lesson saved = lessonRepository.save(lesson);
        log.info("Lesson added: id={} to course={}", saved.getId(), id);
        return LessonResponse.from(saved);
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.COURSES_CACHE, key = "#id")
    public CourseDetailResponse publish(Long id, AuthUser currentUser) {
        Course course = findManagedCourse(id, currentUser);
        if (course.getStatus() != CourseStatus.DRAFT) {
            throw new ApiException(HttpStatus.CONFLICT, "COURSE_NOT_DRAFT", "Only a DRAFT course can be published");
        }
        if (lessonRepository.countByCourseId(id) == 0) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "COURSE_HAS_NO_LESSONS",
                    "A course needs at least one lesson before it can be published");
        }
        course.setStatus(CourseStatus.PUBLISHED);
        log.info("Course published: id={} by user={}", id, currentUser.id());
        return CourseDetailResponse.from(courseRepository.saveAndFlush(course));
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.COURSES_CACHE, key = "#id")
    public CourseDetailResponse archive(Long id, AuthUser currentUser) {
        Course course = findManagedCourse(id, currentUser);
        if (course.getStatus() != CourseStatus.PUBLISHED) {
            throw new ApiException(HttpStatus.CONFLICT, "COURSE_NOT_PUBLISHED", "Only a PUBLISHED course can be archived");
        }
        course.setStatus(CourseStatus.ARCHIVED);
        log.info("Course archived: id={} by user={}", id, currentUser.id());
        return CourseDetailResponse.from(courseRepository.saveAndFlush(course));
    }

    @Transactional(readOnly = true)
    public PageResponse<CourseSummaryResponse> list(String q, CourseLevel level, String tag,
                                                    int page, int size, String sort) {
        Sort sorting = switch (sort.trim().toLowerCase()) {
            case "title" -> Sort.by("title").ascending().and(Sort.by("id").ascending());
            case "newest" -> Sort.by("createdAt").descending().and(Sort.by("id").descending());
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SORT",
                    "sort must be 'title' or 'newest'");
        };
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE), sorting);

        Specification<Course> spec = (root, query, cb) -> cb.equal(root.get("status"), CourseStatus.PUBLISHED);
        if (q != null && !q.isBlank()) {
            String pattern = "%" + escapeLike(q.trim().toLowerCase()) + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(root.<String>get("title")), pattern, '\\'));
        }
        if (level != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("level"), level));
        }
        if (tag != null && !tag.isBlank()) {
            String tagName = tag.trim().toLowerCase();
            spec = spec.and((root, query, cb) -> cb.equal(root.join("tags").get("name"), tagName));
        }

        Page<CourseSummaryResponse> result = courseRepository.findAll(spec, pageable)
                .map(CourseSummaryResponse::from);
        return PageResponse.from(result);
    }

    public CourseDetailResponse getDetails(Long id, AuthUser currentUser) {
        CourseDetailResponse course = detailsProvider.getById(id);
        boolean published = course.status() == CourseStatus.PUBLISHED;
        boolean canSeeUnpublished = currentUser.role() == Role.ADMIN || course.instructorId().equals(currentUser.id());
        if (!published && !canSeeUnpublished) {
            throw new ApiException(HttpStatus.NOT_FOUND, "COURSE_NOT_FOUND", "Course not found");
        }
        return course;
    }

    // ---------- helpers ----------

    private Course findManagedCourse(Long id, AuthUser user) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COURSE_NOT_FOUND", "Course not found"));
        boolean isAdmin = user.role() == Role.ADMIN;
        boolean isOwner = course.getInstructor().getId().equals(user.id());
        if (!isAdmin && !isOwner) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_COURSE_OWNER",
                    "Only the course's instructor or an admin can do this");
        }
        return course;
    }

    private User resolveInstructor(CourseRequest request, AuthUser currentUser) {
        if (currentUser.role() != Role.ADMIN) {
            return userRepository.findById(currentUser.id())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
        }
        if (request.instructorId() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INSTRUCTOR_REQUIRED",
                    "An admin must provide instructorId when creating a course");
        }
        return userRepository.findById(request.instructorId())
                .filter(u -> u.getRole() == Role.INSTRUCTOR)
                .orElseThrow(() -> new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "INVALID_INSTRUCTOR",
                        "instructorId must belong to a user with the INSTRUCTOR role"));
    }

    private void applyRequest(Course course, CourseRequest request) {
        course.setTitle(request.title().trim());
        course.setDescription(request.description().trim());
        course.setLevel(request.level());
        course.setPrerequisite(resolvePrerequisite(request.prerequisiteId(), course.getId()));
        course.getTags().clear();
        course.getTags().addAll(resolveTags(request.tags()));
    }

    private Course resolvePrerequisite(Long prerequisiteId, Long selfId) {
        if (prerequisiteId == null) {
            return null;
        }
        if (prerequisiteId.equals(selfId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PREREQUISITE",
                    "A course cannot be its own prerequisite");
        }
        return courseRepository.findById(prerequisiteId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PREREQUISITE_NOT_FOUND",
                        "Prerequisite course not found"));
    }

    // Tags arrive as names: reuse the ones that exist, create the ones that do not
    private Set<Tag> resolveTags(List<String> names) {
        if (names == null) {
            return new HashSet<>();
        }
        return names.stream()
                .map(n -> n.trim().toLowerCase())
                .filter(n -> !n.isEmpty())
                .distinct()
                .map(n -> tagRepository.findByName(n).orElseGet(() -> tagRepository.save(new Tag(n))))
                .collect(Collectors.toSet());
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}