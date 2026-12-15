package com.hnv.racodesk.clazz.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import com.hnv.racodesk.clazz.entity.ClassStatus;
import com.hnv.racodesk.clazz.entity.TimeOfDay;
import java.util.List;

/** Bộ lọc danh sách lớp (query string). daysOfWeek: các thứ 2..8 (8 = Chủ nhật). */
@Getter
@Setter
@NoArgsConstructor
public class ClassSearchRequest {

    private String keyword;

    private Long courseId;

    private Long teacherId;

    private Long roomId;

    private Long languageId;

    private ClassStatus status;

    private Boolean isOpen;

    private List<Integer> daysOfWeek;

    private TimeOfDay timeOfDay;
}
