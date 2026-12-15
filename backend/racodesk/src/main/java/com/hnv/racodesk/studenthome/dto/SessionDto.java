package com.hnv.racodesk.studenthome.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@AllArgsConstructor
public class SessionDto {

    private LocalDate date;

    private LocalTime startTime;

    private LocalTime endTime;

    private String classCode;

    private String courseName;

    private String roomName;
}
