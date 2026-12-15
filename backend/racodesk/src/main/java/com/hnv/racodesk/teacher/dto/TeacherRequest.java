package com.hnv.racodesk.teacher.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Locale;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Tạo / sửa giảng viên. Email và số điện thoại không bắt buộc; chuỗi rỗng được coi là không nhập. */
@Getter
@Setter
@NoArgsConstructor
public class TeacherRequest {

    @NotBlank(message = "Nhập họ và tên (kèm học vị nếu có)")
    @Size(max = 100, message = "Họ và tên tối đa 100 ký tự")
    private String fullName;

    @Email(message = "Nhập email dạng ten@domain.com")
    @Size(max = 150, message = "Email tối đa 150 ký tự")
    private String email;

    @Pattern(regexp = "^0\\d{9}$", message = "Số điện thoại gồm 10 chữ số, bắt đầu bằng 0")
    private String phone;

    /** false = nghỉ việc. Bỏ trống khi tạo mới = đang làm việc. */
    private Boolean active;

    public void setFullName(String value) {
        this.fullName = value == null ? null : value.trim();
    }

    public void setEmail(String value) {
        this.email = blankToNull(value) == null ? null : value.trim().toLowerCase(Locale.ROOT);
    }

    public void setPhone(String value) {
        this.phone = blankToNull(value) == null ? null : value.trim();
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }
}
