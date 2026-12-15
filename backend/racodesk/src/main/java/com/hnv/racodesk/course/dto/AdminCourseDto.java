package com.hnv.racodesk.course.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import com.hnv.racodesk.course.entity.Course;
import com.hnv.racodesk.course.entity.CourseFormat;
import java.math.BigDecimal;

/** Khóa học cho nhân viên. classCount = tổng số lớp (mọi trạng thái), dùng để chặn xóa/đổi trường khóa. */
@Getter
@AllArgsConstructor
public class AdminCourseDto {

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

    private int classCount;

    public static AdminCourseDto from(Course c, int classCount) {
        return new AdminCourseDto(c.getId(), c.getCode(), c.getName(),
                c.getLevel().getLanguage().getId(), c.getLevel().getLanguage().getName(),
                c.getLevel().getId(), c.getLevel().getName(), c.getDurationMonths(), c.getTotalSessions(),
                c.getFormat(), c.getDefaultMaxStudents(), c.getFee(), c.getDescription(), classCount);
    }
}
