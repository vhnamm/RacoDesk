package com.hnv.racodesk.registration.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import com.hnv.racodesk.registration.entity.Registration;
import com.hnv.racodesk.registration.entity.RegistrationStatus;
import java.time.LocalDateTime;

/** Đơn đăng ký nhìn từ phía nhân viên (kèm học viên và sĩ số lớp tại thời điểm xem). */
@Getter
@AllArgsConstructor
public class AdminRegistrationDto {

    private Long id;

    private String code;

    private RegistrationStatus status;

    private LocalDateTime registeredAt;

    private LocalDateTime processedAt;

    private String rejectReason;

    private Long studentId;

    private String studentCode;

    private String studentName;

    private String studentEmail;

    private String studentPhone;

    private Long classId;

    private String classCode;

    private Long courseId;

    private String courseName;

    private int maxStudents;

    private int confirmedCount;

    public static AdminRegistrationDto from(Registration r) {
        return new AdminRegistrationDto(r.getId(), r.getCode(), r.getStatus(), r.getRegisteredAt(),
                r.getProcessedAt(), r.getRejectReason(), r.getStudent().getId(), r.getStudent().getCode(),
                r.getStudent().getFullName(), r.getStudent().getEmail(), r.getStudent().getPhone(),
                r.getClazz().getId(), r.getClazz().getCode(), r.getClazz().getCourse().getId(), r.getClazz().getCourse().getName(),
                r.getClazz().getMaxStudents(), r.getClazz().getConfirmedCount());
    }
}
