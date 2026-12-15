package com.hnv.racodesk.registration.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Cảnh báo không chặn đăng ký (hiện chưa có trường hợp nào, giữ chỗ cho sau này). */
@Getter
@AllArgsConstructor
public class WarningDto {

    private String code;

    private String message;

    private String classCode;
}
