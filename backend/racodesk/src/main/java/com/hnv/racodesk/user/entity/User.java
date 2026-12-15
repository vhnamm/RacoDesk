package com.hnv.racodesk.user.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class User implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** HV + 6 số (học viên). UNIQUE: uk_users_code */
    @Column(nullable = false, length = 20)
    private String code;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    /** Luôn lưu chữ thường. UNIQUE: uk_users_email */
    @Column(nullable = false, length = 100)
    private String email;

    /** 10 chữ số bắt đầu bằng 0. UNIQUE: uk_users_phone */
    @Column(nullable = false, length = 10)
    private String phone;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    /** DB tự gán (DEFAULT CURRENT_TIMESTAMP / ON UPDATE), entity chỉ đọc. */
    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    /** Đăng nhập bằng email. */
    @Override
    public String getUsername() {
        return email;
    }

    /** is_active = false nghĩa là tài khoản bị khóa. */
    @Override
    public boolean isAccountNonLocked() {
        return active;
    }
}
