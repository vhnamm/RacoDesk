package com.hnv.racodesk.course.service.impl;

import com.hnv.racodesk.catalog.entity.Level;
import com.hnv.racodesk.catalog.repository.LevelRepository;
import com.hnv.racodesk.clazz.repository.ClassRepository;
import com.hnv.racodesk.clazz.repository.CourseCount;
import com.hnv.racodesk.common.exception.BusinessException;
import com.hnv.racodesk.common.exception.ErrorCode;
import com.hnv.racodesk.common.specification.SpecUtils;
import com.hnv.racodesk.common.utils.SortUtils;
import com.hnv.racodesk.course.dto.AdminCourseDto;
import com.hnv.racodesk.course.dto.CourseDto;
import com.hnv.racodesk.course.dto.CourseRequest;
import com.hnv.racodesk.course.dto.CourseSearchRequest;
import com.hnv.racodesk.course.entity.Course;
import com.hnv.racodesk.course.repository.CourseRepository;
import com.hnv.racodesk.course.service.CourseService;
import com.hnv.racodesk.course.specification.CourseSpecification;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CourseServiceImpl implements CourseService {
    /** Tên trường API -> thuộc tính entity (chỉ những trường này được phép sort). */
    private static final Map<String, String> SORTABLE = Map.of(
            "name", "name", "code", "code", "fee", "fee",
            "durationMonths", "durationMonths", "totalSessions", "totalSessions");
    private static final Sort DEFAULT_SORT = Sort.by("name", "id");

    private final CourseRepository courseRepository;
    private final LevelRepository levelRepository;
    private final ClassRepository classRepository;
    private final Clock clock;

    // ------------------------------------------------------------------ học viên / công khai

    @Override
    @Transactional(readOnly = true)
    public Page<CourseDto> search(CourseSearchRequest filter, Pageable pageable) {
        Page<Course> page = findPage(filter, pageable);
        Map<Long, Integer> open = countMap(page, true);
        return page.map(c -> CourseDto.from(c, open.getOrDefault(c.getId(), 0)));
    }

    @Override
    @Transactional(readOnly = true)
    public CourseDto getById(Long id) {
        Course c = getCourse(id);
        return CourseDto.from(c, countAccepting(List.of(id)).getOrDefault(id, 0));
    }

    // ------------------------------------------------------------------ nhân viên

    @Override
    @Transactional(readOnly = true)
    public Page<AdminCourseDto> adminSearch(CourseSearchRequest filter, Pageable pageable) {
        Page<Course> page = findPage(filter, pageable);
        Map<Long, Integer> total = countMap(page, false);
        return page.map(c -> AdminCourseDto.from(c, total.getOrDefault(c.getId(), 0)));
    }

    @Override
    @Transactional(readOnly = true)
    public AdminCourseDto adminGetById(Long id) {
        return AdminCourseDto.from(getCourse(id), (int) classRepository.countByCourseId(id));
    }

    @Override
    @Transactional
    public AdminCourseDto create(CourseRequest req) {
        String code = req.getCode();
        Level level = resolveLevel(req);
        ensureCodeFree(code, -1L);

        Course c = new Course();
        apply(c, req, code, level);
        // saveAndFlush: uk_courses_code nổ ngay tại đây (đăng ký đồng thời) -> GlobalExceptionHandler đổi thành COURSE_CODE_EXISTS.
        return AdminCourseDto.from(courseRepository.saveAndFlush(c), 0);
    }

    @Override
    @Transactional
    public AdminCourseDto update(Long id, CourseRequest req) {
        Course c = getCourse(id);
        String code = req.getCode();
        Level level = resolveLevel(req);
        ensureCodeFree(code, id);

        long classCount = classRepository.countByCourseId(id);
        // Có lớp rồi thì đổi số buổi / trình độ sẽ làm sai end_date của các lớp.
        if (classCount > 0 && (c.getTotalSessions() != req.getTotalSessions()
                || !c.getLevel().getId().equals(level.getId()))) {
            throw new BusinessException(ErrorCode.COURSE_LOCKED_FIELDS);
        }
        apply(c, req, code, level);
        return AdminCourseDto.from(courseRepository.saveAndFlush(c), (int) classCount);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Course c = getCourse(id);
        long classCount = classRepository.countByCourseId(id);
        if (classCount > 0) {
            throw new BusinessException(ErrorCode.COURSE_HAS_CLASSES,
                    "Khóa học đang có " + classCount + " lớp, không thể xóa");
        }
        c.setDeleted(true);
    }

    // ------------------------------------------------------------------ nội bộ

    private Page<Course> findPage(CourseSearchRequest f, Pageable pageable) {
        if (f.getFeeMin() != null && f.getFeeMax() != null && f.getFeeMin().compareTo(f.getFeeMax()) > 0) {
            throw BusinessException.validation("feeMin", "Học phí từ không được lớn hơn học phí đến");
        }
        checkLevelBelongsToLanguage(f.getLanguageId(), f.getLevelId());

        Specification<Course> spec = SpecUtils.allOf(
                CourseSpecification.keyword(f.getKeyword()),
                CourseSpecification.language(f.getLanguageId()),
                CourseSpecification.level(f.getLevelId()),
                CourseSpecification.durationMonths(f.getDurationMonths()),
                CourseSpecification.format(f.getFormat()),
                CourseSpecification.feeBetween(f.getFeeMin(), f.getFeeMax()),
                CourseSpecification.hasAcceptingClass(f.getHasOpenClass(), LocalDate.now(clock)));
        return courseRepository.findAll(spec, SortUtils.sanitize(pageable, SORTABLE, DEFAULT_SORT));
    }

    /** accepting = true: số lớp đang nhận đăng ký; false: tổng số lớp. Một truy vấn gộp cho cả trang. */
    private Map<Long, Integer> countMap(Page<Course> page, boolean accepting) {
        List<Long> ids = page.getContent().stream().map(Course::getId).toList();
        return accepting ? countAccepting(ids) : countAll(ids);
    }

    private Map<Long, Integer> countAccepting(List<Long> ids) {
        if (ids.isEmpty()) return Map.of();
        return toMap(classRepository.countAcceptingByCourse(ids, LocalDate.now(clock)));
    }

    private Map<Long, Integer> countAll(List<Long> ids) {
        if (ids.isEmpty()) return Map.of();
        return toMap(classRepository.countByCourse(ids));
    }

    private static Map<Long, Integer> toMap(List<CourseCount> rows) {
        return rows.stream().collect(Collectors.toMap(CourseCount::getCourseId, r -> (int) r.getTotal()));
    }

    private Course getCourse(Long id) {
        return courseRepository.findWithLevelById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy khóa học"));
    }

    private Level resolveLevel(CourseRequest req) {
        Level level = levelRepository.findById(req.getLevelId())
                .orElseThrow(() -> BusinessException.validation("levelId", "Trình độ không tồn tại"));
        if (req.getLanguageId() != null && !level.getLanguage().getId().equals(req.getLanguageId())) {
            throw new BusinessException(ErrorCode.LEVEL_LANGUAGE_MISMATCH);
        }
        return level;
    }

    private void checkLevelBelongsToLanguage(Long languageId, Long levelId) {
        if (languageId == null || levelId == null) return;
        Level level = levelRepository.findById(levelId).orElse(null);
        if (level != null && !level.getLanguage().getId().equals(languageId)) {
            throw new BusinessException(ErrorCode.LEVEL_LANGUAGE_MISMATCH);
        }
    }

    private void ensureCodeFree(String code, long excludeId) {
        if (courseRepository.countByCodeIncludingDeleted(code, excludeId) > 0) {
            throw new BusinessException(ErrorCode.COURSE_CODE_EXISTS);
        }
    }

    private static void apply(Course c, CourseRequest req, String code, Level level) {
        c.setCode(code);
        c.setName(req.getName());
        c.setLevel(level);
        c.setDurationMonths(req.getDurationMonths());
        c.setTotalSessions(req.getTotalSessions());
        c.setFormat(req.getFormat());
        c.setDefaultMaxStudents(req.getDefaultMaxStudents());
        c.setFee(req.getFee());
        c.setDescription(req.getDescription() == null || req.getDescription().isBlank() ? null : req.getDescription().trim());
    }
}
