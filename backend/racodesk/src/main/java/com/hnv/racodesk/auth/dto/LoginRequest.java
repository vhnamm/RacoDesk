package com.hnv.racodesk.auth.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.validation.constraints.NotBlank;

@Getter
@Setter
@NoArgsConstructor
public class LoginRequest {

    @NotBlank(message = "Nhập email hoặc số điện thoại")
    private String identifier;

    @NotBlank(message = "Nhập mật khẩu")
    private String password;
}
