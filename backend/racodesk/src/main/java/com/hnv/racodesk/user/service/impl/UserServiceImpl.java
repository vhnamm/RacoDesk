package com.hnv.racodesk.user.service.impl;

import com.hnv.racodesk.common.exception.BusinessException;
import com.hnv.racodesk.common.exception.ErrorCode;
import com.hnv.racodesk.common.specification.SpecUtils;
import com.hnv.racodesk.common.utils.SortUtils;
import com.hnv.racodesk.registration.dto.RegistrationDto;
import com.hnv.racodesk.registration.entity.RegistrationStatus;
import com.hnv.racodesk.registration.repository.RegistrationRepository;
import com.hnv.racodesk.registration.repository.StudentCount;
import com.hnv.racodesk.user.dto.ProfileDto;
import com.hnv.racodesk.user.dto.ProfileUpdateRequest;
import com.hnv.racodesk.user.dto.StudentDetailDto;
import com.hnv.racodesk.user.dto.StudentListDto;
import com.hnv.racodesk.user.entity.Role;
import com.hnv.racodesk.user.entity.User;
import com.hnv.racodesk.user.repository.UserRepository;
import com.hnv.racodesk.user.service.UserService;
import com.hnv.racodesk.user.specification.StudentSpecification;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private static final Map<String, String> SORTABLE = Map.of(
            "fullName", "fullName", "code", "code", "email", "email", "createdAt", "createdAt");
    private static final Sort DEFAULT_SORT = Sort.by("fullName", "id");

    private final UserRepository userRepository;
    private final RegistrationRepository registrationRepository;
    private final Clock clock;

    @Override
    public ProfileDto getProfile(Long userId) {
        return profileOf(load(userId));
    }

    @Override
    @Transactional
    public ProfileDto updateProfile(Long userId, ProfileUpdateRequest r) {
        User u = load(userId);
        userRepository.findByEmail(r.getEmail()).filter(o -> !o.getId().equals(userId))
                .ifPresent(o -> { throw new BusinessException(ErrorCode.EMAIL_EXISTS); });
        userRepository.findByPhone(r.getPhone()).filter(o -> !o.getId().equals(userId))
                .ifPresent(o -> { throw new BusinessException(ErrorCode.PHONE_EXISTS); });
        u.setFullName(r.getFullName());
        u.setEmail(r.getEmail());
        u.setPhone(r.getPhone());
        u.setDateOfBirth(r.getDateOfBirth());
        userRepository.flush(); // trùng đồng thời: uk_users_email / uk_users_phone được GlobalExceptionHandler map
        return profileOf(u);
    }

    @Override
    public Page<StudentListDto> searchStudents(String keyword, Pageable pageable) {
        Page<User> page = userRepository.findAll(
                SpecUtils.allOf(StudentSpecification.isStudent(), StudentSpecification.keyword(keyword)),
                SortUtils.sanitize(pageable, SORTABLE, DEFAULT_SORT));
        Map<Long, StudentCount> counts = new HashMap<>();
        if (page.hasContent()) {
            registrationRepository.countByStudents(page.getContent().stream().map(User::getId).toList())
                    .forEach(c -> counts.put(c.getStudentId(), c));
        }
        return page.map(u -> {
            StudentCount c = counts.get(u.getId());
            return StudentListDto.from(u, c == null ? 0 : c.getTotal(), c == null || c.getActive() == null ? 0 : c.getActive());
        });
    }

    @Override
    public StudentDetailDto studentDetail(Long studentId) {
        User u = load(studentId);
        LocalDate today = LocalDate.now(clock);
        List<RegistrationDto> regs = registrationRepository.findByStudentIdOrderByRegisteredAtDescIdDesc(studentId)
                .stream().map(r -> RegistrationDto.from(r, today)).toList();
        return new StudentDetailDto(profileOf(u), u.isActive(), regs);
    }

    /** Chỉ học viên: id của nhân viên hay không tồn tại đều là 404. */
    private User load(Long id) {
        return userRepository.findById(id).filter(u -> u.getRole() == Role.STUDENT)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy học viên"));
    }

    private ProfileDto profileOf(User u) {
        return ProfileDto.from(u,
                registrationRepository.countByStudentIdAndStatus(u.getId(), RegistrationStatus.CONFIRMED),
                registrationRepository.countByStudentIdAndStatus(u.getId(), RegistrationStatus.COMPLETED));
    }
}
