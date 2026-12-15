package com.hnv.racodesk.registration.entity;

import com.hnv.racodesk.clazz.entity.ClassEntity;
import com.hnv.racodesk.user.entity.User;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Cột sinh active_class_id trong DB (dùng cho uk_registrations_active)
 * KHÔNG được map vào entity.
 */
@Entity
@Table(name = "registrations")
@Getter
@Setter
@NoArgsConstructor
public class Registration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** DK-YYYYMMDD-XXXXX. UNIQUE: uk_registrations_code */
    @Column(nullable = false, length = 20)
    private String code;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "class_id", nullable = false)
    private ClassEntity clazz;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RegistrationStatus status = RegistrationStatus.PENDING;

    @Column(name = "registered_at", nullable = false)
    private LocalDateTime registeredAt;

    /** Nhân viên xử lý (xác nhận / từ chối). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "processed_by")
    private User processedBy;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    /** Bắt buộc khi REJECTED, tối đa 255 ký tự (chk_registrations_reject). */
    @Column(name = "reject_reason", length = 255)
    private String rejectReason;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    @Version
    private Long version;

    public void confirm(User staff, LocalDateTime now) {
        this.status = RegistrationStatus.CONFIRMED;
        this.processedBy = staff;
        this.processedAt = now;
    }

    public void reject(User staff, String reason, LocalDateTime now) {
        this.status = RegistrationStatus.REJECTED;
        this.rejectReason = reason;
        this.processedBy = staff;
        this.processedAt = now;
    }

    public void cancel(LocalDateTime now) {
        this.status = RegistrationStatus.CANCELLED;
        this.cancelledAt = now;
    }
}
