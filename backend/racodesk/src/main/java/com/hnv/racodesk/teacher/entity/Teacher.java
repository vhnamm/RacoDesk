package com.hnv.racodesk.teacher.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "teachers")
@Getter
@Setter
@NoArgsConstructor
public class Teacher {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(length = 150)
    private String email;

    @Column(length = 10)
    private String phone;

    /** false = giảng viên đã nghỉ, không được gán vào lớp mới. */
    @Column(name = "is_active", nullable = false)
    private boolean active = true;
}
