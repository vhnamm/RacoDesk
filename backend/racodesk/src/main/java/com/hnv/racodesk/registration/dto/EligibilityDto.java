package com.hnv.racodesk.registration.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/** reasonCode = tên ErrorCode khi canRegister = false (CLASS_NOT_OPEN, CLASS_ALREADY_STARTED, CLASS_FULL, ALREADY_REGISTERED, STUDENT_SCHEDULE_CONFLICT, SAME_COURSE_REGISTERED). */
@Getter
@AllArgsConstructor
public class EligibilityDto {

    private boolean canRegister;

    private String reasonCode;

    private String message;

    private List<WarningDto> warnings;
}
