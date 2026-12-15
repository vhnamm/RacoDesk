package com.hnv.racodesk.registration.controller;

import com.hnv.racodesk.common.response.ApiResponse;
import com.hnv.racodesk.registration.dto.CreateRegistrationResult;
import com.hnv.racodesk.registration.dto.EligibilityDto;
import com.hnv.racodesk.registration.dto.RegistrationDto;
import com.hnv.racodesk.registration.dto.RegistrationRequest;
import com.hnv.racodesk.registration.service.RegistrationService;
import com.hnv.racodesk.user.entity.User;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/student")
@PreAuthorize("hasRole('STUDENT')")
@RequiredArgsConstructor
public class StudentRegistrationController {
    private final RegistrationService registrationService;

    @GetMapping("/classes/{classId}/eligibility")
    public ResponseEntity<ApiResponse<EligibilityDto>> eligibility(@AuthenticationPrincipal User student,
                                                                   @PathVariable Long classId) {
        return ResponseEntity.ok(ApiResponse.ok(registrationService.eligibility(student.getId(), classId)));
    }

    @PostMapping("/registrations")
    public ResponseEntity<ApiResponse<CreateRegistrationResult>> register(@AuthenticationPrincipal User student,
                                                                         @Valid @RequestBody RegistrationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(registrationService.register(student.getId(), request.getClassId())));
    }

    @GetMapping("/registrations")
    public ResponseEntity<ApiResponse<Page<RegistrationDto>>> mine(@AuthenticationPrincipal User student,
                                                                   @RequestParam(defaultValue = "CURRENT") String tab,
                                                                   Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(registrationService.mine(student.getId(), tab, pageable)));
    }

    @GetMapping("/registrations/recent")
    public ResponseEntity<ApiResponse<List<RegistrationDto>>> recent(@AuthenticationPrincipal User student,
                                                                     @RequestParam(defaultValue = "4") int limit) {
        return ResponseEntity.ok(ApiResponse.ok(registrationService.recent(student.getId(), limit)));
    }

    @PostMapping("/registrations/{id}/cancel")
    public ResponseEntity<ApiResponse<RegistrationDto>> cancel(@AuthenticationPrincipal User student,
                                                               @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(registrationService.cancel(student.getId(), id)));
    }
}
