package com.hnv.racodesk.clazz.controller;

import com.hnv.racodesk.clazz.dto.ClassDto;
import com.hnv.racodesk.clazz.service.ClassService;
import com.hnv.racodesk.common.response.ApiResponse;
import com.hnv.racodesk.user.entity.User;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Công khai (đã đăng nhập thì kèm myRegistrationStatus). */
@RestController
@RequestMapping("/api/courses/{courseId}/classes")
@RequiredArgsConstructor
public class ClassController {
    private final ClassService classService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<ClassDto>>> openClasses(@PathVariable Long courseId,
                                                                   @AuthenticationPrincipal Object principal) {
        Long studentId = principal instanceof User u ? u.getId() : null;
        return ResponseEntity.ok(ApiResponse.ok(classService.openClassesOfCourse(courseId, studentId)));
    }
}
