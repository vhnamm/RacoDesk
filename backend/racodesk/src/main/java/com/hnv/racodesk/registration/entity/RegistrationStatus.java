package com.hnv.racodesk.registration.entity;

public enum RegistrationStatus {
    PENDING, CONFIRMED, REJECTED, CANCELLED, COMPLETED;

    /** Đơn còn hiệu lực (giữ ràng buộc không đặt trùng lớp). */
    public boolean isActive() {
        return this == PENDING || this == CONFIRMED;
    }
}
