package com.hnv.racodesk.registration.service.impl;

import com.hnv.racodesk.common.exception.BusinessException;
import com.hnv.racodesk.common.exception.ErrorCode;
import com.hnv.racodesk.common.utils.SortUtils;
import com.hnv.racodesk.registration.dto.CreateRegistrationResult;
import com.hnv.racodesk.registration.dto.EligibilityDto;
import com.hnv.racodesk.registration.dto.RegistrationDto;
import com.hnv.racodesk.registration.entity.RegistrationStatus;
import com.hnv.racodesk.registration.repository.RegistrationRepository;
import com.hnv.racodesk.registration.service.RegistrationEligibilityChecker;
import com.hnv.racodesk.registration.service.RegistrationService;
import com.hnv.racodesk.registration.entity.Registration;
import com.hnv.racodesk.user.repository.UserRepository;
import com.hnv.racodesk.common.util.CodeGenerator;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RegistrationServiceImpl implements RegistrationService {

    private static final Set<RegistrationStatus> CURRENT = EnumSet.of(RegistrationStatus.PENDING, RegistrationStatus.CONFIRMED);
    private static final Set<RegistrationStatus> HISTORY =
            EnumSet.of(RegistrationStatus.REJECTED, RegistrationStatus.CANCELLED, RegistrationStatus.COMPLETED);
    private static final Map<String, String> SORTABLE = Map.of("registeredAt", "registeredAt", "code", "code");
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Order.desc("registeredAt"), Sort.Order.desc("id"));

    private final UserRepository userRepository;
    private final CodeGenerator codeGenerator;
    private final RegistrationEligibilityChecker checker;
    private final RegistrationRepository registrationRepository;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public EligibilityDto eligibility(Long studentId, Long classId) {
        RegistrationEligibilityChecker.Result r = checker.check(studentId, classId);
        if (r.error() != null) {
            return new EligibilityDto(false, r.error().name(), r.message(), List.of());
        }
        return new EligibilityDto(true, null, null, r.warnings());
    }

    /**
     * Không tăng confirmedCount (D1). Flush ngay để ràng buộc UNIQUE nổ tại đây: đặt trùng lớp (bấm đúp, 2 tab)
     * bị uk_registrations_active chặn và GlobalExceptionHandler đổi thành ALREADY_REGISTERED.
     */
    @Override
    @Transactional
    public CreateRegistrationResult register(Long studentId, Long classId) {
        RegistrationEligibilityChecker.Result result = checker.check(studentId, classId);
        result.throwIfBlocked();
        Registration r = new Registration();
        r.setCode(codeGenerator.registrationCode(LocalDate.now(clock)));
        r.setStudent(userRepository.getReferenceById(studentId));
        r.setClazz(result.clazz());
        r.setStatus(RegistrationStatus.PENDING);
        r.setRegisteredAt(LocalDateTime.now(clock));
        registrationRepository.saveAndFlush(r);
        return new CreateRegistrationResult(r.getId(), r.getCode(), r.getStatus(), result.warnings());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RegistrationDto> mine(Long studentId, String tab, Pageable pageable) {
        Set<RegistrationStatus> statuses = switch (tab == null ? "CURRENT" : tab.toUpperCase()) {
            case "CURRENT" -> CURRENT;
            case "HISTORY" -> HISTORY;
            default -> throw BusinessException.validation("tab", "tab chỉ nhận CURRENT hoặc HISTORY");
        };
        LocalDate today = LocalDate.now(clock);
        return registrationRepository
                .findByStudentIdAndStatusIn(studentId, statuses, SortUtils.sanitize(pageable, SORTABLE, DEFAULT_SORT))
                .map(r -> RegistrationDto.from(r, today));
    }

    @Override
    @Transactional(readOnly = true)
    public List<RegistrationDto> recent(Long studentId, int limit) {
        if (limit < 1 || limit > 20) throw BusinessException.validation("limit", "limit từ 1 đến 20");
        LocalDate today = LocalDate.now(clock);
        return registrationRepository.findByStudentIdAndStatusIn(studentId, EnumSet.allOf(RegistrationStatus.class),
                        PageRequest.of(0, limit, DEFAULT_SORT))
                .map(r -> RegistrationDto.from(r, today)).getContent();
    }

    /** Chỉ đơn của chính học viên; không thấy thì 404 (không lộ đơn của người khác). */
    @Override
    @Transactional
    public RegistrationDto cancel(Long studentId, Long registrationId) {
        Registration r = registrationRepository.findByIdAndStudentId(registrationId, studentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn đăng ký"));
        if (!r.getStatus().isActive()) throw new BusinessException(ErrorCode.INVALID_REGISTRATION_STATE);
        LocalDate today = LocalDate.now(clock);
        if (!today.isBefore(r.getClazz().getStartDate())) throw new BusinessException(ErrorCode.CANCEL_DEADLINE_PASSED);
        if (r.getStatus() == RegistrationStatus.CONFIRMED) r.getClazz().decreaseConfirmed();
        r.cancel(LocalDateTime.now(clock));
        registrationRepository.flush(); // lệch version (nhân viên vừa duyệt cùng lúc) → CONCURRENT_UPDATE
        return RegistrationDto.from(r, today);
    }
}
