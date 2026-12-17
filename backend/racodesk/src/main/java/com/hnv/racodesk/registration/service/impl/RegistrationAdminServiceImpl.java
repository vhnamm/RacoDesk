package com.hnv.racodesk.registration.service.impl;

import com.hnv.racodesk.clazz.entity.ClassEntity;
import com.hnv.racodesk.clazz.repository.ClassRepository;
import com.hnv.racodesk.common.exception.BusinessException;
import com.hnv.racodesk.common.exception.ErrorCode;
import com.hnv.racodesk.common.specification.SpecUtils;
import com.hnv.racodesk.common.utils.SortUtils;
import com.hnv.racodesk.registration.dto.AdminRegistrationDto;
import com.hnv.racodesk.registration.dto.AdminRegistrationSearchRequest;
import com.hnv.racodesk.registration.dto.RegistrationCountsDto;
import com.hnv.racodesk.registration.entity.Registration;
import com.hnv.racodesk.registration.entity.RegistrationStatus;
import com.hnv.racodesk.registration.repository.RegistrationRepository;
import com.hnv.racodesk.registration.repository.StatusCount;
import com.hnv.racodesk.registration.service.RegistrationAdminService;
import com.hnv.racodesk.user.repository.UserRepository;
import com.hnv.racodesk.registration.specification.RegistrationSpecification;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RegistrationAdminServiceImpl implements RegistrationAdminService {

    private static final Map<String, String> SORTABLE = Map.of(
            "registeredAt", "registeredAt", "code", "code", "status", "status",
            "studentName", "student.fullName", "classCode", "clazz.code");
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Order.desc("registeredAt"), Sort.Order.desc("id"));

    private final RegistrationRepository registrationRepository;
    private final UserRepository userRepository;
    private final ClassRepository classRepository;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public Page<AdminRegistrationDto> search(AdminRegistrationSearchRequest f, Pageable pageable) {
        return registrationRepository.findAll(SpecUtils.allOf(
                        RegistrationSpecification.status(f.getStatus()),
                        RegistrationSpecification.clazz(f.getClassId()),
                        RegistrationSpecification.keyword(f.getKeyword())),
                SortUtils.sanitize(pageable, SORTABLE, DEFAULT_SORT)).map(AdminRegistrationDto::from);
    }

    @Override
    @Transactional(readOnly = true)
    public RegistrationCountsDto counts() {
        Map<RegistrationStatus, Long> m = new EnumMap<>(RegistrationStatus.class);
        for (StatusCount c : registrationRepository.countByStatus()) m.put(c.getStatus(), c.getTotal());
        long all = m.values().stream().mapToLong(Long::longValue).sum();
        return new RegistrationCountsDto(all, m.getOrDefault(RegistrationStatus.PENDING, 0L),
                m.getOrDefault(RegistrationStatus.CONFIRMED, 0L), m.getOrDefault(RegistrationStatus.REJECTED, 0L),
                m.getOrDefault(RegistrationStatus.CANCELLED, 0L), m.getOrDefault(RegistrationStatus.COMPLETED, 0L));
    }

    /**
     * Slot cuối: hai nhân viên duyệt hai đơn khác nhau của lớp 24/25 cùng UPDATE một dòng classes. Người commit sau
     * lệch @Version nên nhận CONCURRENT_UPDATE (tải lại sẽ thấy 25/25); chk_classes_count trong DB chặn vượt sĩ số.
     * Không kiểm tra isOpen: đơn nộp trước khi đóng lớp vẫn được duyệt. Hạn duyệt: hôm nay <= ngày khai giảng.
     */
    @Override
    @Transactional
    public AdminRegistrationDto confirm(Long registrationId, Long staffId) {
        Registration r = pending(registrationId);
        if (LocalDate.now(clock).isAfter(r.getClazz().getStartDate())) {
            throw new BusinessException(ErrorCode.CLASS_ALREADY_STARTED);
        }
        r.getClazz().increaseConfirmed();
        r.confirm(userRepository.getReferenceById(staffId), LocalDateTime.now(clock));
        registrationRepository.flush();
        return AdminRegistrationDto.from(r);
    }

    @Override
    @Transactional
    public AdminRegistrationDto reject(Long registrationId, Long staffId, String reason) {
        Registration r = pending(registrationId);
        r.reject(userRepository.getReferenceById(staffId), reason, LocalDateTime.now(clock));
        registrationRepository.flush();
        return AdminRegistrationDto.from(r);
    }

    /**
     * Một giao dịch: lớp cũ -1, lớp mới +1, đơn đổi class_id. Hai nhân viên cùng chuyển vào slot cuối của lớp mới
     * thì @Version của lớp mới làm người commit sau nhận CONCURRENT_UPDATE; chk_classes_count chặn vượt sĩ số,
     * uk_registrations_active chặn học viên có hai đơn hiệu lực ở cùng lớp. Lớp mới không cần đang mở nhận đăng ký.
     */
    @Override
    @Transactional
    public AdminRegistrationDto transfer(Long registrationId, Long targetClassId) {
        Registration r = registrationRepository.findWithDetailsById(registrationId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn đăng ký"));
        if (r.getStatus() != RegistrationStatus.CONFIRMED) throw new BusinessException(ErrorCode.INVALID_REGISTRATION_STATE);
        ClassEntity from = r.getClazz();
        ClassEntity to = classRepository.findById(targetClassId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy lớp muốn chuyển đến"));
        if (to.getId().equals(from.getId())) throw new BusinessException(ErrorCode.TRANSFER_SAME_CLASS);
        if (!to.getCourse().getId().equals(from.getCourse().getId())) {
            throw new BusinessException(ErrorCode.TRANSFER_DIFFERENT_COURSE);
        }
        if (!LocalDate.now(clock).isBefore(to.getStartDate())) throw new BusinessException(ErrorCode.CLASS_ALREADY_STARTED);
        if (registrationRepository.existsByStudentIdAndClazzIdAndStatusIn(r.getStudent().getId(), to.getId(),
                EnumSet.of(RegistrationStatus.PENDING, RegistrationStatus.CONFIRMED))) {
            throw new BusinessException(ErrorCode.STUDENT_ALREADY_IN_CLASS);
        }
        to.increaseConfirmed(); // ném CLASS_FULL nếu lớp mới đã đủ
        from.decreaseConfirmed();
        r.setClazz(to);
        registrationRepository.flush();
        return AdminRegistrationDto.from(r);
    }

    private Registration pending(Long id) {
        Registration r = registrationRepository.findWithDetailsById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy đơn đăng ký"));
        if (r.getStatus() != RegistrationStatus.PENDING) throw new BusinessException(ErrorCode.INVALID_REGISTRATION_STATE);
        return r;
    }
}
