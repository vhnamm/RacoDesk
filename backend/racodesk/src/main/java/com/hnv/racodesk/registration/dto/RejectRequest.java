package com.hnv.racodesk.registration.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Getter
@Setter
@NoArgsConstructor
public class RejectRequest {

    @NotBlank(message = "Nhập lý do từ chối")
    @Size(max = 255, message = "Lý do tối đa 255 ký tự")
    private String reason;

    public void setReason(String value) {
        this.reason = value == null ? null : value.trim();
    }
}
