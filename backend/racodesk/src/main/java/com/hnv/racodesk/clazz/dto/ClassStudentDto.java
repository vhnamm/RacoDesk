package com.hnv.racodesk.clazz.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import com.hnv.racodesk.registration.entity.Registration;
import com.hnv.racodesk.registration.entity.RegistrationStatus;
import java.time.LocalDateTime;

/** Một học viên trong Drawer "DS HV" của lớp. */
@Getter
@AllArgsConstructor
public class ClassStudentDto {

    private Long registrationId;

    private String registrationCode;

    private RegistrationStatus status;

    private LocalDateTime registeredAt;

    private Long studentId;

    private String studentCode;

    private String fullName;

    private String email;

    private String phone;

    public static ClassStudentDto from(Registration r) {
        return new ClassStudentDto(r.getId(), r.getCode(), r.getStatus(), r.getRegisteredAt(),
                r.getStudent().getId(), r.getStudent().getCode(), r.getStudent().getFullName(),
                r.getStudent().getEmail(), r.getStudent().getPhone());
    }
}
