package com.hnv.racodesk.registration.service;

import com.hnv.racodesk.clazz.entity.ClassEntity;
import com.hnv.racodesk.clazz.entity.ClassSchedule;
import com.hnv.racodesk.clazz.repository.ClassRepository;
import com.hnv.racodesk.common.exception.BusinessException;
import com.hnv.racodesk.common.exception.ErrorCode;
import com.hnv.racodesk.common.util.TimeRange;
import com.hnv.racodesk.course.repository.CourseRepository;
import com.hnv.racodesk.registration.dto.WarningDto;
import com.hnv.racodesk.registration.entity.Registration;
import com.hnv.racodesk.registration.entity.RegistrationStatus;
import com.hnv.racodesk.registration.repository.RegistrationRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Điều kiện đăng ký (BACKEND.md 7.3), dùng chung cho endpoint eligibility và bước tạo đơn.
 * Phải gọi trong một transaction (lazy-load lịch học).
 */
@Component
@RequiredArgsConstructor
public class RegistrationEligibilityChecker {

    /** error != null: không được đăng ký (kể cả trùng lịch). warnings: để dành cho cảnh báo không chặn (hiện chưa có). */
    public record Result(ClassEntity clazz, ErrorCode error, String message, List<WarningDto> warnings) {
        public void throwIfBlocked() {
            if (error != null) throw new BusinessException(error, message);
        }
    }

    private final ClassRepository classRepository;
    private final CourseRepository courseRepository;
    private final RegistrationRepository registrationRepository;
    private final Clock clock;

    public Result check(Long studentId, Long classId) {
        ClassEntity c = classRepository.findWithDetailsById(classId)
                .filter(x -> courseRepository.existsById(x.getCourse().getId()))
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy lớp học"));
        LocalDate today = LocalDate.now(clock);

        if (!c.isOpen()) return blocked(c, ErrorCode.CLASS_NOT_OPEN);
        if (!today.isBefore(c.getStartDate())) return blocked(c, ErrorCode.CLASS_ALREADY_STARTED);
        if (c.getConfirmedCount() >= c.getMaxStudents()) return blocked(c, ErrorCode.CLASS_FULL);

        if (registrationRepository.existsByStudentIdAndClazzIdAndStatusIn(studentId, classId,
                EnumSet.of(RegistrationStatus.PENDING, RegistrationStatus.CONFIRMED))) {
            return blocked(c, ErrorCode.ALREADY_REGISTERED); // kiểm tra sớm; thứ chặn thật là uk_registrations_active
        }

        for (Registration r : registrationRepository.findActiveOthers(
                studentId, EnumSet.of(RegistrationStatus.PENDING, RegistrationStatus.CONFIRMED), classId)) {
            ClassEntity other = r.getClazz();
            if (overlaps(c, other)) {
                return new Result(c, ErrorCode.STUDENT_SCHEDULE_CONFLICT,
                        "Lịch học trùng với lớp " + other.getCode() + " bạn đang học hoặc chờ duyệt", List.of());
            }
            if (other.getCourse().getId().equals(c.getCourse().getId())) {
                return new Result(c, ErrorCode.SAME_COURSE_REGISTERED,
                        "Bạn đã đăng ký lớp " + other.getCode() + " của cùng khóa học này", List.of());
            }
        }
        return new Result(c, null, null, List.of());
    }

    private Result blocked(ClassEntity c, ErrorCode error) {
        return new Result(c, error, error.getDefaultMessage(), List.of());
    }

    /** Hai lớp có khoảng ngày giao nhau và có một thứ chung với khung giờ chồng nhau. */
    private static boolean overlaps(ClassEntity a, ClassEntity b) {
        if (a.getStartDate().isAfter(b.getEndDate()) || b.getStartDate().isAfter(a.getEndDate())) return false;
        for (ClassSchedule x : a.getSchedules()) {
            for (ClassSchedule y : b.getSchedules()) {
                if (x.getDayOfWeek() == y.getDayOfWeek()
                        && new TimeRange(x.getStartTime(), x.getEndTime())
                        .overlaps(new TimeRange(y.getStartTime(), y.getEndTime()))) {
                    return true;
                }
            }
        }
        return false;
    }
}
