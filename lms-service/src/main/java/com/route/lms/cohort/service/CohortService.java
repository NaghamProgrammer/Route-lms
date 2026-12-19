package com.route.lms.cohort.service;

import com.route.lms.cohort.dto.CohortRequest;
import com.route.lms.cohort.dto.CohortResponse;
import com.route.lms.cohort.entity.Cohort;
import com.route.lms.cohort.entity.CohortStatus;
import com.route.lms.cohort.repository.CohortRepository;
import com.route.lms.common.exception.ApiException;
import com.route.lms.course.entity.Course;
import com.route.lms.course.entity.CourseStatus;
import com.route.lms.course.repository.CourseRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class CohortService {

    // COMPLETED is only reached by closing the cohort (a later task), never by this map
    private static final Map<CohortStatus, Set<CohortStatus>> ALLOWED_TRANSITIONS = Map.of(
            CohortStatus.OPEN, Set.of(CohortStatus.IN_PROGRESS, CohortStatus.CANCELLED),
            CohortStatus.IN_PROGRESS, Set.of(CohortStatus.CANCELLED),
            CohortStatus.COMPLETED, Set.of(),
            CohortStatus.CANCELLED, Set.of());

    private final CohortRepository cohortRepository;
    private final CourseRepository courseRepository;

    @Transactional
    public CohortResponse open(CohortRequest request) {
        Course course = courseRepository.findById(request.courseId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COURSE_NOT_FOUND", "Course not found"));
        if (course.getStatus() != CourseStatus.PUBLISHED) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "COURSE_NOT_PUBLISHED",
                    "A cohort can only be opened for a PUBLISHED course");
        }
        if (!request.endDate().isAfter(request.startDate())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DATES", "endDate must be after startDate");
        }
        Cohort cohort = new Cohort();
        cohort.setCourse(course);
        cohort.setName(request.name().trim());
        cohort.setStartDate(request.startDate());
        cohort.setEndDate(request.endDate());
        cohort.setCapacity(request.capacity());
        Cohort saved = cohortRepository.save(cohort);
        log.info("Cohort opened: id={} course={}", saved.getId(), course.getId());
        return CohortResponse.from(saved);
    }

    @Transactional
    public CohortResponse changeStatus(Long id, CohortStatus newStatus) {
        Cohort cohort = cohortRepository.findWithCourseById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COHORT_NOT_FOUND", "Cohort not found"));
        if (!ALLOWED_TRANSITIONS.get(cohort.getStatus()).contains(newStatus)) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_STATUS_TRANSITION",
                    "A cohort cannot change from " + cohort.getStatus() + " to " + newStatus);
        }
        cohort.setStatus(newStatus);
        log.info("Cohort {} is now {}", id, newStatus);
        return CohortResponse.from(cohortRepository.save(cohort));
    }

    @Transactional(readOnly = true)
    public List<CohortResponse> listOpen(Long courseId) {
        List<Cohort> cohorts = courseId == null
                ? cohortRepository.findByStatusOrderByStartDateAsc(CohortStatus.OPEN)
                : cohortRepository.findByCourseIdAndStatusOrderByStartDateAsc(courseId, CohortStatus.OPEN);
        return cohorts.stream().map(CohortResponse::from).toList();
    }
}