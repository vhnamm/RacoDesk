package com.hnv.racodesk.teacher.dto;

import com.hnv.racodesk.teacher.entity.Teacher;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** classCount: tổng số lớp (mọi trạng thái) giảng viên được gán. */
@Getter
@AllArgsConstructor
public class AdminTeacherDto {

    private Long id;

    private String fullName;

    private String email;

    private String phone;

    private boolean active;

    private int classCount;

    public static AdminTeacherDto from(Teacher t, int classCount) {
        return new AdminTeacherDto(t.getId(), t.getFullName(), t.getEmail(), t.getPhone(), t.isActive(), classCount);
    }
}
