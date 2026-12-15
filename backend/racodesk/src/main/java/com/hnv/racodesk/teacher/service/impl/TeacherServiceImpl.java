package com.hnv.racodesk.teacher.service.impl;

import com.hnv.racodesk.clazz.repository.ClassRepository;
import com.hnv.racodesk.common.exception.BusinessException;
import com.hnv.racodesk.common.exception.ErrorCode;
import com.hnv.racodesk.common.specification.SpecUtils;
import com.hnv.racodesk.common.utils.SortUtils;
import com.hnv.racodesk.teacher.dto.AdminTeacherDto;
import com.hnv.racodesk.teacher.dto.TeacherDto;
import com.hnv.racodesk.teacher.dto.TeacherRequest;
import com.hnv.racodesk.teacher.dto.TeacherSearchRequest;
import com.hnv.racodesk.teacher.entity.Teacher;
import com.hnv.racodesk.teacher.repository.TeacherRepository;
import com.hnv.racodesk.teacher.service.TeacherService;
import com.hnv.racodesk.teacher.specification.TeacherSpecification;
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
public class TeacherServiceImpl implements TeacherService {
    /** Tên trường API -> thuộc tính entity (chỉ những trường này được phép sort). */
    private static final Map<String, String> SORTABLE = Map.of("fullName", "fullName", "email", "email");
    private static final Sort DEFAULT_SORT = Sort.by("fullName", "id");

    private final TeacherRepository teacherRepository;
    private final ClassRepository classRepository;

    @Override
    @Transactional(readOnly = true)
    public List<TeacherDto> getActiveTeachers() {
        return teacherRepository.findAllByActiveTrueOrderByFullNameAsc().stream().map(TeacherDto::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AdminTeacherDto> search(TeacherSearchRequest f, Pageable pageable) {
        Page<Teacher> page = teacherRepository.findAll(
                SpecUtils.allOf(TeacherSpecification.keyword(f.getKeyword()), TeacherSpecification.active(f.getActive())),
                SortUtils.sanitize(pageable, SORTABLE, DEFAULT_SORT));
        List<Long> ids = page.getContent().stream().map(Teacher::getId).toList();
        Map<Long, Integer> counts = new HashMap<>();
        if (!ids.isEmpty()) {
            for (Object[] row : classRepository.countByTeacher(ids)) {
                counts.put((Long) row[0], ((Long) row[1]).intValue());
            }
        }
        return page.map(t -> AdminTeacherDto.from(t, counts.getOrDefault(t.getId(), 0)));
    }

    @Override
    @Transactional(readOnly = true)
    public AdminTeacherDto getById(Long id) {
        return AdminTeacherDto.from(getTeacher(id), (int) classRepository.countByTeacherId(id));
    }

    @Override
    @Transactional
    public AdminTeacherDto create(TeacherRequest r) {
        Teacher t = new Teacher();
        apply(t, r, 0L);
        teacherRepository.saveAndFlush(t);
        return AdminTeacherDto.from(t, 0);
    }

    @Override
    @Transactional
    public AdminTeacherDto update(Long id, TeacherRequest r) {
        Teacher t = getTeacher(id);
        apply(t, r, id);
        teacherRepository.flush();
        return AdminTeacherDto.from(t, (int) classRepository.countByTeacherId(id));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Teacher t = getTeacher(id);
        long classCount = classRepository.countByTeacherId(id);
        if (classCount > 0) {
            throw new BusinessException(ErrorCode.TEACHER_HAS_CLASSES,
                    "Giảng viên đang có " + classCount + " lớp, không thể xóa. Hãy chuyển sang trạng thái nghỉ việc");
        }
        teacherRepository.delete(t);
        teacherRepository.flush(); // lỗi FK (lớp vừa được tạo cùng lúc) được báo ngay thay vì lúc commit
    }

    private void apply(Teacher t, TeacherRequest r, Long selfId) {
        if (r.getEmail() != null && teacherRepository.existsByEmailAndIdNot(r.getEmail(), selfId)) {
            throw new BusinessException(ErrorCode.TEACHER_EMAIL_EXISTS);
        }
        t.setFullName(r.getFullName());
        t.setEmail(r.getEmail());
        t.setPhone(r.getPhone());
        if (r.getActive() != null) t.setActive(r.getActive());
    }

    private Teacher getTeacher(Long id) {
        return teacherRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy giảng viên"));
    }
}
