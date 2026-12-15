package com.hnv.racodesk.statistics.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDate;

/** Một dòng kết quả truy vấn GROUP BY (dùng trong constructor expression của JPQL). */
@Getter
@AllArgsConstructor
public class ClassStatRow {

    private Long classId;

    private String courseName;

    private String classCode;

    private String languageName;

    private String levelName;

    private LocalDate startDate;

    private Long pending;

    private Integer confirmed;

    private Integer maxStudents;

    private Boolean open;
}
