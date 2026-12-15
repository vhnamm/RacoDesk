package com.hnv.racodesk.registration.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import com.hnv.racodesk.registration.entity.RegistrationStatus;

@Getter
@Setter
@NoArgsConstructor
public class AdminRegistrationSearchRequest {

    private RegistrationStatus status;

    private String keyword;

    private Long classId;
}
