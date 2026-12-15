package com.hnv.racodesk.course.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import com.hnv.racodesk.course.entity.CourseFormat;
import com.hnv.racodesk.common.validation.MultipleOf;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Locale;

@Getter
@Setter
@NoArgsConstructor
public class CourseRequest {

    @NotBlank(message = "Nhập mã khóa học")
    @Pattern(regexp = "^[A-Z0-9-]{3,20}$", message = "Mã khóa học gồm 3-20 ký tự chữ, số hoặc dấu gạch ngang")
    private String code;

    @NotBlank(message = "Nhập tên khóa học")
    @Size(max = 200, message = "Tên khóa học tối đa 200 ký tự")
    private String name;

    /** Không bắt buộc: nếu gửi kèm thì phải khớp ngôn ngữ của trình độ. */
    private Long languageId;

    @NotNull(message = "Chọn trình độ")
    private Long levelId;

    @NotNull(message = "Nhập thời gian học")
    @Min(value = 1, message = "Thời gian học từ 1 đến 60 tháng")
    @Max(value = 60, message = "Thời gian học từ 1 đến 60 tháng")
    private Integer durationMonths;

    @NotNull(message = "Nhập số buổi")
    @Min(value = 1, message = "Số buổi từ 1 đến 200")
    @Max(value = 200, message = "Số buổi từ 1 đến 200")
    private Integer totalSessions;

    @NotNull(message = "Chọn hình thức học")
    private CourseFormat format;

    @NotNull(message = "Nhập sĩ số tối đa mặc định")
    @Min(value = 1, message = "Sĩ số từ 1 đến 100")
    @Max(value = 100, message = "Sĩ số từ 1 đến 100")
    private Integer defaultMaxStudents;

    @NotNull(message = "Nhập học phí")
    @DecimalMin(value = "0", message = "Học phí từ 0 đến 100.000.000")
    @DecimalMax(value = "100000000", message = "Học phí từ 0 đến 100.000.000")
    @MultipleOf(value = 1000, message = "Học phí phải là bội số của 1.000đ")
    private BigDecimal fee;

    private String description;

    public void setCode(String value) {
        this.code = value == null ? null : value.trim().toUpperCase(Locale.ROOT);
    }

    public void setName(String value) {
        this.name = value == null ? null : value.trim();
    }
}
