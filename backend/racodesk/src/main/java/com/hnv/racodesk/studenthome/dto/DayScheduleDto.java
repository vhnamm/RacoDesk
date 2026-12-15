package com.hnv.racodesk.studenthome.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDate;
import java.util.List;

@Getter
@AllArgsConstructor
public class DayScheduleDto {

    private LocalDate date;

    private List<SessionDto> sessions;
}
