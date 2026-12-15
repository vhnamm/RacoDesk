package com.hnv.racodesk.course.controller;

import com.hnv.racodesk.common.response.ApiResponse;
import com.hnv.racodesk.course.dto.CourseDto;
import com.hnv.racodesk.course.dto.CourseSearchRequest;
import com.hnv.racodesk.course.service.CourseService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Công khai: chưa đăng nhập vẫn xem được danh mục khóa học. */
@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
public class CourseController {
    private final CourseService courseService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<CourseDto>>> search(CourseSearchRequest filter, Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(courseService.search(filter, pageable)));
    }

    @GetMapping("/{courseId}")
    public ResponseEntity<ApiResponse<CourseDto>> getById(@PathVariable Long courseId) {
        return ResponseEntity.ok(ApiResponse.ok(courseService.getById(courseId)));
    }
}
