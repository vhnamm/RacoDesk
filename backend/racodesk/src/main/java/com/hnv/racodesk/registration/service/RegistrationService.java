package com.hnv.racodesk.registration.service;

import com.hnv.racodesk.registration.dto.CreateRegistrationResult;
import com.hnv.racodesk.registration.dto.EligibilityDto;
import com.hnv.racodesk.registration.dto.RegistrationDto;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Đăng ký / hủy đăng ký của học viên. studentId luôn lấy từ token, không nhận từ client. */
public interface RegistrationService {

    EligibilityDto eligibility(Long studentId, Long classId);

    CreateRegistrationResult register(Long studentId, Long classId);

    /** tab = CURRENT (PENDING, CONFIRMED) hoặc HISTORY (còn lại). */
    Page<RegistrationDto> mine(Long studentId, String tab, Pageable pageable);

    List<RegistrationDto> recent(Long studentId, int limit);

    RegistrationDto cancel(Long studentId, Long registrationId);
}
