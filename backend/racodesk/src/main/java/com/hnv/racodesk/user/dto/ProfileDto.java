package com.hnv.racodesk.user.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import com.hnv.racodesk.user.entity.User;
import java.time.LocalDate;

/** Hồ sơ học viên kèm 2 chỉ số: số lớp đang học và số đơn đã hoàn tất. */
@Getter
@AllArgsConstructor
public class ProfileDto {

    private Long id;

    private String code;

    private String fullName;

    private String email;

    private String phone;

    private LocalDate dateOfBirth;

    private long activeClasses;

    private long completedRegistrations;

    public static ProfileDto from(User u, long active, long completed) {
        return new ProfileDto(u.getId(), u.getCode(), u.getFullName(), u.getEmail(), u.getPhone(),
                u.getDateOfBirth(), active, completed);
    }
}
