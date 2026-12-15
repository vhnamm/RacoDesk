package com.hnv.racodesk.course.controller;

import com.hnv.racodesk.common.response.ApiResponse;
import com.hnv.racodesk.course.dto.AdminCourseDto;
import com.hnv.racodesk.course.dto.CourseRequest;
import com.hnv.racodesk.course.dto.CourseSearchRequest;
import com.hnv.racodesk.course.service.CourseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/courses")
@PreAuthorize("hasRole('STAFF')")
@RequiredArgsConstructor
public class AdminCourseController {
    private final CourseService courseService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<AdminCourseDto>>> search(CourseSearchRequest filter,
                                                                            Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(courseService.adminSearch(filter, pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AdminCourseDto>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(courseService.adminGetById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AdminCourseDto>> create(@Valid @RequestBody CourseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(courseService.create(request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<AdminCourseDto>> update(@PathVariable Long id,
                                                              @Valid @RequestBody CourseRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(courseService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        courseService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
