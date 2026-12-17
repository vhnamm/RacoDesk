package com.hnv.racodesk.registration.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TransferRequest {

    @NotNull(message = "Chọn lớp muốn chuyển đến")
    private Long targetClassId;
}
