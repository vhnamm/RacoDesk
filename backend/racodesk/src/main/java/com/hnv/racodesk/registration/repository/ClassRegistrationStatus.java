package com.hnv.racodesk.registration.repository;

import com.hnv.racodesk.registration.entity.RegistrationStatus;

/** Trạng thái đơn của một học viên theo từng lớp. */
public interface ClassRegistrationStatus {
    Long getClassId();

    RegistrationStatus getStatus();
}
