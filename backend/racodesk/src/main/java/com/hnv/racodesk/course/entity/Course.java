package com.hnv.racodesk.course.entity;

import com.hnv.racodesk.catalog.entity.Level;
import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

@Entity
@Table(name = "courses")
@SQLRestriction("is_deleted = false")
@Getter
@Setter
@NoArgsConstructor
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Chữ hoa, ^[A-Z0-9-]{3,20}$. UNIQUE: uk_courses_code (kể cả khóa đã xóa mềm). */
    @Column(nullable = false, length = 20)
    private String code;

    @Column(nullable = false, length = 200)
    private String name;

    /** Ngôn ngữ lấy qua level.language. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "level_id", nullable = false)
    private Level level;

    /** 2, 3, 4 hoặc 6. */
    @Column(name = "duration_months", nullable = false)
    private int durationMonths;

    @Column(name = "total_sessions", nullable = false)
    private int totalSessions;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CourseFormat format;

    @Column(name = "default_max_students", nullable = false)
    private int defaultMaxStudents;

    @Column(nullable = false, precision = 12, scale = 0)
    private BigDecimal fee;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "is_deleted", nullable = false)
    private boolean deleted = false;
}
