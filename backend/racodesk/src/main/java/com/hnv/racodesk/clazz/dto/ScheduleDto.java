package com.hnv.racodesk.clazz.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import com.hnv.racodesk.clazz.entity.ClassSchedule;
import java.time.LocalTime;

@Getter
@AllArgsConstructor
public class ScheduleDto {

    private int dayOfWeek;

    private String dayLabel;

    private LocalTime startTime;

    private LocalTime endTime;

    public static ScheduleDto from(ClassSchedule s) {
        return new ScheduleDto(s.getDayOfWeek().getCode(), s.getDayOfWeek().getLabel(), s.getStartTime(), s.getEndTime());
    }
}
