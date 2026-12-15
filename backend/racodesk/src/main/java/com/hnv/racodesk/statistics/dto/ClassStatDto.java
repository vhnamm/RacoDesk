package com.hnv.racodesk.statistics.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDate;

@Getter
@AllArgsConstructor
public class ClassStatDto {

    private Long classId;

    private String courseName;

    private String classCode;

    private String languageName;

    private String levelName;

    private LocalDate startDate;

    private long pending;

    private int confirmed;

    private int maxStudents;

    private double fillRate;

    public static ClassStatDto from(ClassStatRow r) {
        double rate = r.getMaxStudents() == 0 ? 0 : Math.round(r.getConfirmed() * 1000.0 / r.getMaxStudents()) / 10.0;
        return new ClassStatDto(r.getClassId(), r.getCourseName(), r.getClassCode(), r.getLanguageName(), r.getLevelName(),
                r.getStartDate(), r.getPending(), r.getConfirmed(), r.getMaxStudents(), rate);
    }
}
