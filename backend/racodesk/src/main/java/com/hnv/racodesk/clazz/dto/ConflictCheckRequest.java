package com.hnv.racodesk.clazz.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

/** Kiểm tra trùng lịch trực tiếp trên Modal (không lưu). classId: lớp đang sửa (bỏ qua chính nó). */
@Getter
@Setter
@NoArgsConstructor
public class ConflictCheckRequest {

    private Long classId;

    @NotNull(message = "Chọn khóa học")
    private Long courseId;

    @NotNull(message = "Chọn giảng viên")
    private Long teacherId;

    @NotNull(message = "Chọn phòng học")
    private Long roomId;

    @NotNull(message = "Chọn ngày khai giảng")
    private LocalDate startDate;

    @NotEmpty(message = "Chọn ít nhất một ngày học trong tuần")
    private Set<@Min(value = 2, message = "Thứ phải từ 2 đến 8") @Max(value = 8, message = "Thứ phải từ 2 đến 8") Integer> daysOfWeek;

    @NotNull(message = "Chọn giờ bắt đầu")
    private LocalTime startTime;

    @NotNull(message = "Chọn giờ kết thúc")
    private LocalTime endTime;

    @AssertTrue(message = "Giờ kết thúc phải sau giờ bắt đầu")
    public boolean isEndTimeAfterStartTime() {
        return startTime == null || endTime == null || endTime.isAfter(startTime);
    }
}
