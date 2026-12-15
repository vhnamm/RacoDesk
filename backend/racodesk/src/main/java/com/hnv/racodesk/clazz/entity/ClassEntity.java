package com.hnv.racodesk.clazz.entity;

import com.hnv.racodesk.common.exception.BusinessException;
import com.hnv.racodesk.common.exception.ErrorCode;
import com.hnv.racodesk.course.entity.Course;
import com.hnv.racodesk.room.entity.Room;
import com.hnv.racodesk.teacher.entity.Teacher;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** "class" là từ khóa Java nên đặt tên ClassEntity. */
@Entity
@Table(name = "classes")
@Getter
@Setter
@NoArgsConstructor
public class ClassEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Chữ hoa. UNIQUE: uk_classes_code */
    @Column(nullable = false, length = 20)
    private String code;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teacher_id", nullable = false)
    private Teacher teacher;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    /** Tính bởi ScheduleCalculator.computeEndDate khi tạo/sửa lớp. */
    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "max_students", nullable = false)
    private int maxStudents;

    /** Số đơn CONFIRMED + COMPLETED. Chỉ đổi qua increaseConfirmed()/decreaseConfirmed(). */
    @Setter(AccessLevel.NONE)
    @Column(name = "confirmed_count", nullable = false)
    private int confirmedCount = 0;

    /** Chỉ chặn đơn mới; đơn đã nộp trước khi đóng vẫn được duyệt. */
    @Column(name = "is_open", nullable = false)
    private boolean open = true;

    @Version
    private Long version;

    @OneToMany(mappedBy = "clazz", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ClassSchedule> schedules = new ArrayList<>();

    public void addSchedule(ClassSchedule schedule) {
        schedule.setClazz(this);
        schedules.add(schedule);
    }

    public void increaseConfirmed() {
        if (confirmedCount >= maxStudents) {
            throw new BusinessException(ErrorCode.CLASS_FULL);
        }
        confirmedCount++;
    }

    public void decreaseConfirmed() {
        if (confirmedCount <= 0) {
            throw new IllegalStateException("confirmedCount không thể âm");
        }
        confirmedCount--;
    }
}
