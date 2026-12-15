package com.hnv.racodesk.teacher.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import com.hnv.racodesk.teacher.entity.Teacher;

@Getter
@AllArgsConstructor
public class TeacherDto {

    private Long id;

    private String fullName;

    private String email;

    private String phone;

    public static TeacherDto from(Teacher t) {
        return new TeacherDto(t.getId(), t.getFullName(), t.getEmail(), t.getPhone());
    }
}
