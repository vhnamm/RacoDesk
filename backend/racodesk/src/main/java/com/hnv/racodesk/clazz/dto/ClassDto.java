package com.hnv.racodesk.clazz.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import com.hnv.racodesk.clazz.entity.ClassEntity;
import com.hnv.racodesk.clazz.entity.ClassSchedule;
import com.hnv.racodesk.clazz.entity.ClassStatus;
import com.hnv.racodesk.registration.entity.RegistrationStatus;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Lớp học. myRegistrationStatus chỉ có giá trị ở API của học viên (PENDING / CONFIRMED nếu đang có đơn
 * còn hiệu lực cho lớp này), còn lại là null. version dùng để phát hiện 2 người cùng sửa một lớp.
 */
@Getter
@AllArgsConstructor
public class ClassDto {

    private Long id;

    private String code;

    private Long courseId;

    private String courseCode;

    private String courseName;

    private String languageName;

    private String levelName;

    private Long teacherId;

    private String teacherName;

    private Long roomId;

    private String roomName;

    private int roomCapacity;

    private boolean roomOnline;

    private LocalDate startDate;

    private LocalDate endDate;

    private List<ScheduleDto> schedules;

    private int maxStudents;

    private int confirmedCount;

    private int remainingSeats;

    private boolean open;

    private ClassStatus status;

    private boolean acceptingRegistration;

    private RegistrationStatus myRegistrationStatus;

    private Long version;

    public static ClassDto from(ClassEntity c, ClassStatus status, boolean accepting,
                                RegistrationStatus myRegistrationStatus) {
        return new ClassDto(c.getId(), c.getCode(), c.getCourse().getId(), c.getCourse().getCode(),
                c.getCourse().getName(), c.getCourse().getLevel().getLanguage().getName(),
                c.getCourse().getLevel().getName(), c.getTeacher().getId(), c.getTeacher().getFullName(),
                c.getRoom().getId(), c.getRoom().getName(), c.getRoom().getCapacity(), c.getRoom().isOnline(),
                c.getStartDate(), c.getEndDate(),
                c.getSchedules().stream()
                        .sorted(Comparator.comparingInt((ClassSchedule s) -> s.getDayOfWeek().getCode()))
                        .map(ScheduleDto::from).toList(),
                c.getMaxStudents(), c.getConfirmedCount(), c.getMaxStudents() - c.getConfirmedCount(), c.isOpen(),
                status, accepting, myRegistrationStatus, c.getVersion());
    }
}
