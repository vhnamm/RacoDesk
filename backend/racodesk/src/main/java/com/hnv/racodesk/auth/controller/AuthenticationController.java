package com.hnv.racodesk.auth.controller;

import com.hnv.racodesk.auth.dto.LoginRequest;
import com.hnv.racodesk.auth.dto.LoginResponse;
import com.hnv.racodesk.auth.dto.RegisterRequest;
import com.hnv.racodesk.auth.dto.UserResponse;
import com.hnv.racodesk.auth.service.AuthenticationService;
import com.hnv.racodesk.common.response.ApiResponse;
import com.hnv.racodesk.common.utils.CookieUtil;
import com.hnv.racodesk.common.utils.HeaderUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthenticationController {
    public static final String REFRESH_COOKIE = "refreshToken";
    public static final String COOKIE_PATH = "/api/auth";

    private final AuthenticationService authenticationService;

    @Value("${app.jwt.refresh-ttl}")
    private Duration refreshTtl;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@Valid @RequestBody LoginRequest loginRequest,
                                                            HttpServletResponse response) {
        LoginResponse loginResponse = authenticationService.login(loginRequest);
        CookieUtil.addCookie(response, REFRESH_COOKIE, loginResponse.getRefreshToken(), COOKIE_PATH, refreshTtl, true);
        return ResponseEntity.ok(ApiResponse.ok(loginResponse));
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserResponse>> register(@Valid @RequestBody RegisterRequest registerRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(authenticationService.register(registerRequest)));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            HttpServletRequest request,
            HttpServletResponse response,
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        authenticationService.logout(refreshToken, HeaderUtil.extractBearerToken(request));
        CookieUtil.deleteCookie(response, REFRESH_COOKIE, COOKIE_PATH);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    @PostMapping("/refresh-token")
    public ResponseEntity<ApiResponse<LoginResponse>> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        return ResponseEntity.ok(ApiResponse.ok(authenticationService.refresh(refreshToken)));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> me() {
        return ResponseEntity.ok(ApiResponse.ok(authenticationService.getCurrentUser()));
    }
}
