package com.route.lms.course.controller;

import com.route.lms.common.dto.PageResponse;
import com.route.lms.course.dto.CourseDetailResponse;
import com.route.lms.course.dto.CourseRequest;
import com.route.lms.course.dto.CourseSummaryResponse;
import com.route.lms.course.dto.LessonRequest;
import com.route.lms.course.dto.LessonResponse;
import com.route.lms.course.entity.CourseLevel;
import com.route.lms.course.service.CourseService;
import com.route.lms.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/courses")
@RequiredArgsConstructor
@Tag(name = "Courses")
public class CourseController {

    private final CourseService courseService;

    @Operation(summary = "Create a course (INSTRUCTOR or ADMIN)")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    @PostMapping
    public ResponseEntity<CourseDetailResponse> create(@Valid @RequestBody CourseRequest request,
                                                       @AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.status(HttpStatus.CREATED).body(courseService.create(request, user));
    }

    @Operation(summary = "Update a course (its instructor or ADMIN)")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    @PutMapping("/{id}")
    public CourseDetailResponse update(@PathVariable Long id, @Valid @RequestBody CourseRequest request,
                                       @AuthenticationPrincipal AuthUser user) {
        return courseService.update(id, request, user);
    }

    @Operation(summary = "Add a lesson to a course (its instructor or ADMIN)")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    @PostMapping("/{id}/lessons")
    public ResponseEntity<LessonResponse> addLesson(@PathVariable Long id, @Valid @RequestBody LessonRequest request,
                                                    @AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.status(HttpStatus.CREATED).body(courseService.addLesson(id, request, user));
    }

    @Operation(summary = "Publish a DRAFT course that has at least one lesson")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    @PatchMapping("/{id}/publish")
    public CourseDetailResponse publish(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return courseService.publish(id, user);
    }

    @Operation(summary = "Archive a PUBLISHED course")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    @PatchMapping("/{id}/archive")
    public CourseDetailResponse archive(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return courseService.archive(id, user);
    }

    @Operation(summary = "List published courses with search, filters, paging and sorting")
    @GetMapping
    public PageResponse<CourseSummaryResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) CourseLevel level,
            @RequestParam(required = false) String tag,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "newest") String sort) {
        return courseService.list(q, level, tag, page, size, sort);
    }

    @Operation(summary = "Get a course with its instructor, tags and lessons")
    @GetMapping("/{id}")
    public CourseDetailResponse details(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return courseService.getDetails(id, user);
    }
}