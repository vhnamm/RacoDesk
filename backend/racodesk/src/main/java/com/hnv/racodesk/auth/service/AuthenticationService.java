package com.hnv.racodesk.auth.service;

import com.hnv.racodesk.auth.dto.ChangePasswordRequest;
import com.hnv.racodesk.auth.dto.LoginRequest;
import com.hnv.racodesk.auth.dto.LoginResponse;
import com.hnv.racodesk.auth.dto.RegisterRequest;
import com.hnv.racodesk.auth.dto.UserResponse;

public interface AuthenticationService {
    LoginResponse login(LoginRequest loginRequest);

    UserResponse register(RegisterRequest registerRequest);

    void logout(String refreshToken, String accessToken);

    LoginResponse refresh(String refreshToken);

    UserResponse getCurrentUser();

    void changePassword(ChangePasswordRequest request, String accessToken);
}
