package com.hnv.racodesk.clazz.entity;

import com.hnv.racodesk.common.util.DayOfWeekVn;
import com.hnv.racodesk.common.util.DayOfWeekVnConverter;
import jakarta.persistence.*;
import java.time.LocalTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "class_schedules")
@Getter
@Setter
@NoArgsConstructor
public class ClassSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "class_id", nullable = false)
    private ClassEntity clazz;

    /** Lưu 2..8 (8 = Chủ nhật). */
    @Convert(converter = DayOfWeekVnConverter.class)
    @Column(name = "day_of_week", nullable = false)
    private DayOfWeekVn dayOfWeek;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    /** Phải sau start_time (chk_schedule_time), không qua nửa đêm. */
    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;
}
