package com.hnv.racodesk.registration.controller;

import com.hnv.racodesk.common.response.ApiResponse;
import com.hnv.racodesk.registration.dto.AdminRegistrationDto;
import com.hnv.racodesk.registration.dto.AdminRegistrationSearchRequest;
import com.hnv.racodesk.registration.dto.RegistrationCountsDto;
import com.hnv.racodesk.registration.dto.RejectRequest;
import com.hnv.racodesk.registration.dto.TransferRequest;
import com.hnv.racodesk.registration.service.RegistrationAdminService;
import com.hnv.racodesk.user.entity.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/registrations")
@PreAuthorize("hasRole('STAFF')")
@RequiredArgsConstructor
public class AdminRegistrationController {
    private final RegistrationAdminService adminService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<AdminRegistrationDto>>> search(AdminRegistrationSearchRequest filter,
                                                                          Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.search(filter, pageable)));
    }

    @GetMapping("/counts")
    public ResponseEntity<ApiResponse<RegistrationCountsDto>> counts() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.counts()));
    }

    @PostMapping("/{id}/confirm")
    public ResponseEntity<ApiResponse<AdminRegistrationDto>> confirm(@AuthenticationPrincipal User staff,
                                                                     @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.confirm(id, staff.getId())));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<ApiResponse<AdminRegistrationDto>> reject(@AuthenticationPrincipal User staff,
                                                                    @PathVariable Long id,
                                                                    @Valid @RequestBody RejectRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.reject(id, staff.getId(), request.getReason())));
    }

    @PostMapping("/{id}/transfer")
    public ResponseEntity<ApiResponse<AdminRegistrationDto>> transfer(@PathVariable Long id,
                                                                      @Valid @RequestBody TransferRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.transfer(id, request.getTargetClassId())));
    }
}
