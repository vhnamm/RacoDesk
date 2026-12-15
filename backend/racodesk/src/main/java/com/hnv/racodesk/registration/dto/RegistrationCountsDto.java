package com.hnv.racodesk.registration.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Số đếm trên các Tab và badge Sidebar. */
@Getter
@AllArgsConstructor
public class RegistrationCountsDto {

    private long all;

    private long pending;

    private long confirmed;

    private long rejected;

    private long cancelled;

    private long completed;
}
