package com.hnv.racodesk.user.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import com.hnv.racodesk.registration.dto.RegistrationDto;
import java.util.List;

/** Drawer chi tiết học viên: hồ sơ + toàn bộ đơn (mọi trạng thái), mới nhất trước. */
@Getter
@AllArgsConstructor
public class StudentDetailDto {

    private ProfileDto profile;

    private boolean active;

    private List<RegistrationDto> registrations;
}
