package com.hnv.racodesk.clazz.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalTime;

/** Một xung đột lịch. type = TEACHER | ROOM. message là câu sẵn sàng hiển thị trong Alert. */
@Getter
@AllArgsConstructor
public class ConflictDto {

    private String type;

    private Long classId;

    private String classCode;

    private int dayOfWeek;

    private String dayLabel;

    private LocalTime startTime;

    private LocalTime endTime;

    private String message;
}
