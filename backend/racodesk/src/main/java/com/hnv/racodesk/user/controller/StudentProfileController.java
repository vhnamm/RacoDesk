package com.hnv.racodesk.user.controller;

import com.hnv.racodesk.common.response.ApiResponse;
import com.hnv.racodesk.user.dto.ProfileDto;
import com.hnv.racodesk.user.dto.ProfileUpdateRequest;
import com.hnv.racodesk.user.entity.User;
import com.hnv.racodesk.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/student/profile")
@PreAuthorize("hasRole('STUDENT')")
@RequiredArgsConstructor
public class StudentProfileController {
    private final UserService userService;

    @GetMapping
    public ResponseEntity<ApiResponse<ProfileDto>> get(@AuthenticationPrincipal User student) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getProfile(student.getId())));
    }

    @PutMapping
    public ResponseEntity<ApiResponse<ProfileDto>> update(@AuthenticationPrincipal User student,
                                                          @Valid @RequestBody ProfileUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(userService.updateProfile(student.getId(), request)));
    }
}
