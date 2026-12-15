package com.hnv.racodesk.teacher.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Bộ lọc danh sách giảng viên (query string). active: true = đang làm, false = đã nghỉ, bỏ trống = tất cả. */
@Getter
@Setter
@NoArgsConstructor
public class TeacherSearchRequest {

    private String keyword;

    private Boolean active;
}
