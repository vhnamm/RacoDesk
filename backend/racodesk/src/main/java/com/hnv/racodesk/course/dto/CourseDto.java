package com.hnv.racodesk.course.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import com.hnv.racodesk.course.entity.Course;
import com.hnv.racodesk.course.entity.CourseFormat;
import java.math.BigDecimal;

/** Khóa học cho học viên (công khai). openClassCount = số lớp đang nhận đăng ký. */
@Getter
@AllArgsConstructor
public class CourseDto {

    private Long id;

    private String code;

    private String name;

    private Long languageId;

    private String languageName;

    private Long levelId;

    private String levelName;

    private int durationMonths;

    private int totalSessions;

    private CourseFormat format;

    private int defaultMaxStudents;

    private BigDecimal fee;

    private String description;

    private int openClassCount;

    public static CourseDto from(Course c, int openClassCount) {
        return new CourseDto(c.getId(), c.getCode(), c.getName(),
                c.getLevel().getLanguage().getId(), c.getLevel().getLanguage().getName(),
                c.getLevel().getId(), c.getLevel().getName(), c.getDurationMonths(), c.getTotalSessions(),
                c.getFormat(), c.getDefaultMaxStudents(), c.getFee(), c.getDescription(), openClassCount);
    }
}
