package com.route.lms.course.service;

import com.route.lms.common.exception.ApiException;
import com.route.lms.config.CacheConfig;
import com.route.lms.course.dto.CourseDetailResponse;
import com.route.lms.course.entity.Course;
import com.route.lms.course.repository.CourseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class CourseDetailsProvider {

    private final CourseRepository courseRepository;

    @Cacheable(cacheNames = CacheConfig.COURSES_CACHE, key = "#id")
    @Transactional(readOnly = true)
    public CourseDetailResponse getById(Long id) {
        // STEP A: the simple version. Lazy loading causes extra queries (the N+1 problem).
//        Course course = courseRepository.findById(id)
//                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COURSE_NOT_FOUND", "Course not found"));

        // STEP B: the fixed version. Swap the line above for this one:
         Course course = courseRepository.findDetailsById(id)
         .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COURSE_NOT_FOUND", "Course not found"));

        return CourseDetailResponse.from(course);
    }
}