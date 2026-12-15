package com.hnv.racodesk.studenthome.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import com.hnv.racodesk.clazz.dto.ScheduleDto;
import com.hnv.racodesk.clazz.entity.ClassStatus;
import java.time.LocalDate;
import java.util.List;

/** Lớp của học viên kèm tiến độ (không có điểm danh, không trừ ngày lễ). */
@Getter
@AllArgsConstructor
public class StudentClassDto {

    private Long registrationId;

    private Long classId;

    private String classCode;

    private String courseName;

    private String languageName;

    private String levelName;

    private String teacherName;

    private String roomName;

    private LocalDate startDate;

    private LocalDate endDate;

    private ClassStatus status;

    private List<ScheduleDto> schedules;

    private int completedSessions;

    private int totalSessions;
}
