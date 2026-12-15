package com.hnv.racodesk.registration.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import com.hnv.racodesk.clazz.dto.ScheduleDto;
import com.hnv.racodesk.clazz.entity.ClassEntity;
import com.hnv.racodesk.clazz.entity.ClassSchedule;
import com.hnv.racodesk.registration.entity.Registration;
import com.hnv.racodesk.registration.entity.RegistrationStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/** Đơn đăng ký nhìn từ phía học viên. canCancel = đơn còn hiệu lực và chưa đến ngày khai giảng. */
@Getter
@AllArgsConstructor
public class RegistrationDto {

    private Long id;

    private String code;

    private RegistrationStatus status;

    private LocalDateTime registeredAt;

    private LocalDateTime processedAt;

    private LocalDateTime cancelledAt;

    private String rejectReason;

    private boolean canCancel;

    private Long classId;

    private String classCode;

    private Long courseId;

    private String courseName;

    private String languageName;

    private String levelName;

    private String teacherName;

    private String roomName;

    private LocalDate startDate;

    private LocalDate endDate;

    private List<ScheduleDto> schedules;

    public static RegistrationDto from(Registration r, LocalDate today) {
        ClassEntity c = r.getClazz();
        boolean canCancel = r.getStatus().isActive() && today.isBefore(c.getStartDate());
        return new RegistrationDto(r.getId(), r.getCode(), r.getStatus(), r.getRegisteredAt(), r.getProcessedAt(),
                r.getCancelledAt(), r.getRejectReason(), canCancel, c.getId(), c.getCode(), c.getCourse().getId(),
                c.getCourse().getName(), c.getCourse().getLevel().getLanguage().getName(),
                c.getCourse().getLevel().getName(), c.getTeacher().getFullName(), c.getRoom().getName(),
                c.getStartDate(), c.getEndDate(),
                c.getSchedules().stream()
                        .sorted(Comparator.comparingInt((ClassSchedule s) -> s.getDayOfWeek().getCode()))
                        .map(ScheduleDto::from).toList());
    }
}
