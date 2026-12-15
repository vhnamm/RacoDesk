package com.hnv.racodesk.auth.controller;

import com.hnv.racodesk.auth.dto.ChangePasswordRequest;
import com.hnv.racodesk.auth.service.AuthenticationService;
import com.hnv.racodesk.common.response.ApiResponse;
import com.hnv.racodesk.common.utils.CookieUtil;
import com.hnv.racodesk.common.utils.HeaderUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/student")
@PreAuthorize("hasRole('STUDENT')")
@RequiredArgsConstructor
public class StudentPasswordController {
    private final AuthenticationService authenticationService;

    @PutMapping("/password")
    public ResponseEntity<ApiResponse<Void>> changePassword(@Valid @RequestBody ChangePasswordRequest request,
                                                            HttpServletRequest httpRequest,
                                                            HttpServletResponse response) {
        authenticationService.changePassword(request, HeaderUtil.extractBearerToken(httpRequest));
        CookieUtil.deleteCookie(response, AuthenticationController.REFRESH_COOKIE, AuthenticationController.COOKIE_PATH);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
