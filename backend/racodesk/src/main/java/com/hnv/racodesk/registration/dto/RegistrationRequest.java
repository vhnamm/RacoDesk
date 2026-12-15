package com.hnv.racodesk.registration.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.validation.constraints.NotNull;

@Getter
@Setter
@NoArgsConstructor
public class RegistrationRequest {

    @NotNull(message = "Chọn lớp cần đăng ký")
    private Long classId;
}
