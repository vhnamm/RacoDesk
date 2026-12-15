package com.hnv.racodesk.clazz.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.validation.constraints.NotNull;

@Getter
@Setter
@NoArgsConstructor
public class SetOpenRequest {

    @NotNull(message = "Chọn trạng thái nhận đăng ký")
    private Boolean isOpen;
}
