package com.hnv.racodesk.registration.service;

import com.hnv.racodesk.registration.dto.AdminRegistrationDto;
import com.hnv.racodesk.registration.dto.AdminRegistrationSearchRequest;
import com.hnv.racodesk.registration.dto.RegistrationCountsDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Duyệt đơn của nhân viên. */
public interface RegistrationAdminService {

    Page<AdminRegistrationDto> search(AdminRegistrationSearchRequest filter, Pageable pageable);

    RegistrationCountsDto counts();

    AdminRegistrationDto confirm(Long registrationId, Long staffId);

    AdminRegistrationDto reject(Long registrationId, Long staffId, String reason);
}
