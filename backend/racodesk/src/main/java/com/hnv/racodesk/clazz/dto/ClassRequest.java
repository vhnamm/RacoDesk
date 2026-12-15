package com.hnv.racodesk.clazz.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Locale;
import java.util.Set;

/** Tạo / sửa lớp. Mọi ngày học dùng chung một khung giờ. version: bản đã đọc (dùng khi sửa). */
@Getter
@Setter
@NoArgsConstructor
public class ClassRequest {

    @NotBlank(message = "Nhập mã lớp")
    @Pattern(regexp = "^[A-Z0-9-]{3,20}$", message = "Mã lớp gồm 3-20 ký tự chữ, số hoặc dấu gạch ngang")
    private String code;

    @NotNull(message = "Chọn khóa học")
    private Long courseId;

    @NotNull(message = "Chọn giảng viên")
    private Long teacherId;

    @NotNull(message = "Chọn phòng học")
    private Long roomId;

    @NotNull(message = "Chọn ngày khai giảng")
    private LocalDate startDate;

    @NotNull(message = "Nhập sĩ số tối đa")
    @Min(value = 1, message = "Sĩ số từ 1 đến 100")
    @Max(value = 100, message = "Sĩ số từ 1 đến 100")
    private Integer maxStudents;

    @NotEmpty(message = "Chọn ít nhất một ngày học trong tuần")
    private Set<@Min(value = 2, message = "Thứ phải từ 2 đến 8") @Max(value = 8, message = "Thứ phải từ 2 đến 8") Integer> daysOfWeek;

    @NotNull(message = "Chọn giờ bắt đầu")
    private LocalTime startTime;

    @NotNull(message = "Chọn giờ kết thúc")
    private LocalTime endTime;

    private Long version;

    public void setCode(String value) {
        this.code = value == null ? null : value.trim().toUpperCase(Locale.ROOT);
    }

    @AssertTrue(message = "Giờ kết thúc phải sau giờ bắt đầu")
    public boolean isEndTimeAfterStartTime() {
        return startTime == null || endTime == null || endTime.isAfter(startTime);
    }
}
