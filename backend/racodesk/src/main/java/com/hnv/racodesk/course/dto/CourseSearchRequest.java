package com.hnv.racodesk.course.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import com.hnv.racodesk.course.entity.CourseFormat;
import java.math.BigDecimal;

/** Bộ lọc danh sách khóa học (query string). */
@Getter
@Setter
@NoArgsConstructor
public class CourseSearchRequest {

    private String keyword;

    private Long languageId;

    private Long levelId;

    private Integer durationMonths;

    private CourseFormat format;

    private BigDecimal feeMin;

    private BigDecimal feeMax;

    private Boolean hasOpenClass;
}
