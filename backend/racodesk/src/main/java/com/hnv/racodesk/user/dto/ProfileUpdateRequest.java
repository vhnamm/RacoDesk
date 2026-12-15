package com.hnv.racodesk.user.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;
import java.util.Locale;

/** Học viên chỉ sửa được 4 trường này; code / role / isActive không nhận từ client. */
@Getter
@Setter
@NoArgsConstructor
public class ProfileUpdateRequest {

    @NotBlank(message = "Nhập họ và tên")
    @Size(max = 100, message = "Họ và tên tối đa 100 ký tự")
    private String fullName;

    @NotBlank(message = "Nhập email")
    @Email(message = "Nhập email dạng ten@domain.com")
    @Size(max = 150, message = "Email tối đa 150 ký tự")
    private String email;

    @NotBlank(message = "Nhập số điện thoại")
    @Pattern(regexp = "^0\\d{9}$", message = "Số điện thoại gồm 10 chữ số, bắt đầu bằng 0")
    private String phone;

    @Past(message = "Ngày sinh phải ở quá khứ")
    private LocalDate dateOfBirth;

    public void setFullName(String value) {
        this.fullName = value == null ? null : value.trim();
    }

    public void setEmail(String value) {
        this.email = value == null ? null : value.trim().toLowerCase(Locale.ROOT);
    }

    public void setPhone(String value) {
        this.phone = value == null ? null : value.trim();
    }

    @AssertTrue(message = "Tuổi phải từ 6 đến 100")
    public boolean isAgeValid() {
        if (dateOfBirth == null) return true;
        int age = Period.between(dateOfBirth, LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"))).getYears();
        return age >= 6 && age <= 100;
    }
}
