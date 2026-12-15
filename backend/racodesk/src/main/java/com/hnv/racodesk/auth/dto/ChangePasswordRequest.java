package com.hnv.racodesk.auth.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Getter
@Setter
@NoArgsConstructor
public class ChangePasswordRequest {

    @NotBlank(message = "Nhập mật khẩu hiện tại")
    private String oldPassword;

    @NotBlank(message = "Nhập mật khẩu mới")
    @Size(min = 8, max = 72, message = "Mật khẩu mới từ 8 đến 72 ký tự")
    private String newPassword;
}
