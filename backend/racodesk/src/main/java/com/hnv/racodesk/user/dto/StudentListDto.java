package com.hnv.racodesk.user.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import com.hnv.racodesk.user.entity.User;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class StudentListDto {

    private Long id;

    private String code;

    private String fullName;

    private String email;

    private String phone;

    private LocalDate dateOfBirth;

    private boolean active;

    private LocalDateTime createdAt;

    private long totalRegistrations;

    private long activeClasses;

    public static StudentListDto from(User u, long total, long active) {
        return new StudentListDto(u.getId(), u.getCode(), u.getFullName(), u.getEmail(), u.getPhone(),
                u.getDateOfBirth(), u.isActive(), u.getCreatedAt(), total, active);
    }
}
