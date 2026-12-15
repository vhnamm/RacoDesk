package com.hnv.racodesk.registration.repository;

import com.hnv.racodesk.registration.entity.RegistrationStatus;

public interface StatusCount {
    RegistrationStatus getStatus();

    long getTotal();
}
