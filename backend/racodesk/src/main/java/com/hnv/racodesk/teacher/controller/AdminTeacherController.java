package com.hnv.racodesk.teacher.controller;

import com.hnv.racodesk.common.response.ApiResponse;
import com.hnv.racodesk.teacher.dto.AdminTeacherDto;
import com.hnv.racodesk.teacher.dto.TeacherDto;
import com.hnv.racodesk.teacher.dto.TeacherRequest;
import com.hnv.racodesk.teacher.dto.TeacherSearchRequest;
import com.hnv.racodesk.teacher.service.TeacherService;
import jakarta.validation.Valid;
import java.util.List;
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
@RequestMapping("/api/admin/teachers")
@PreAuthorize("hasRole('STAFF')")
@RequiredArgsConstructor
public class AdminTeacherController {
    private final TeacherService teacherService;

    /** Quản lý giảng viên: tìm kiếm (keyword, active) + phân trang. */
    @GetMapping
    public ResponseEntity<ApiResponse<Page<AdminTeacherDto>>> search(TeacherSearchRequest filter, Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(teacherService.search(filter, pageable)));
    }

    /** Dropdown giảng viên trong Modal lớp học (chỉ người đang làm việc). */
    @GetMapping("/options")
    public ResponseEntity<ApiResponse<List<TeacherDto>>> options() {
        return ResponseEntity.ok(ApiResponse.ok(teacherService.getActiveTeachers()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AdminTeacherDto>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(teacherService.getById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AdminTeacherDto>> create(@Valid @RequestBody TeacherRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(teacherService.create(request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<AdminTeacherDto>> update(@PathVariable Long id,
                                                               @Valid @RequestBody TeacherRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(teacherService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        teacherService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
