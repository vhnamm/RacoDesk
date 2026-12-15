package com.hnv.racodesk.registration.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import com.hnv.racodesk.registration.entity.RegistrationStatus;
import java.util.List;

@Getter
@AllArgsConstructor
public class CreateRegistrationResult {

    private Long id;

    private String code;

    private RegistrationStatus status;

    private List<WarningDto> warnings;
}
