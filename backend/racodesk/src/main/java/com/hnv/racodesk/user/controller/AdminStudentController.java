package com.hnv.racodesk.user.controller;

import com.hnv.racodesk.common.response.ApiResponse;
import com.hnv.racodesk.user.dto.StudentDetailDto;
import com.hnv.racodesk.user.dto.StudentListDto;
import com.hnv.racodesk.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/students")
@PreAuthorize("hasRole('STAFF')")
@RequiredArgsConstructor
public class AdminStudentController {
    private final UserService userService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<StudentListDto>>> search(@RequestParam(required = false) String keyword,
                                                                    Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(userService.searchStudents(keyword, pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<StudentDetailDto>> detail(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(userService.studentDetail(id)));
    }
}
