package com.hnv.racodesk.clazz.service.impl;

import com.hnv.racodesk.clazz.dto.ClassDto;
import com.hnv.racodesk.clazz.dto.ClassRequest;
import com.hnv.racodesk.clazz.dto.ClassSearchRequest;
import com.hnv.racodesk.clazz.dto.ClassStudentDto;
import com.hnv.racodesk.clazz.dto.ConflictCheckRequest;
import com.hnv.racodesk.clazz.dto.ConflictDto;
import com.hnv.racodesk.clazz.entity.ClassEntity;
import com.hnv.racodesk.clazz.entity.ClassSchedule;
import com.hnv.racodesk.clazz.entity.ClassStatus;
import com.hnv.racodesk.clazz.repository.ClassRepository;
import com.hnv.racodesk.clazz.service.ClassService;
import com.hnv.racodesk.clazz.specification.ClassSpecification;
import com.hnv.racodesk.common.exception.BusinessException;
import com.hnv.racodesk.common.exception.ErrorCode;
import com.hnv.racodesk.common.specification.SpecUtils;
import com.hnv.racodesk.common.util.DayOfWeekVn;
import com.hnv.racodesk.common.util.ScheduleCalculator;
import com.hnv.racodesk.common.util.TimeRange;
import com.hnv.racodesk.common.utils.SortUtils;
import com.hnv.racodesk.course.entity.Course;
import com.hnv.racodesk.course.repository.CourseRepository;
import com.hnv.racodesk.registration.entity.RegistrationStatus;
import com.hnv.racodesk.registration.repository.ClassRegistrationStatus;
import com.hnv.racodesk.registration.repository.RegistrationRepository;
import com.hnv.racodesk.room.entity.Room;
import com.hnv.racodesk.room.repository.RoomRepository;
import com.hnv.racodesk.teacher.entity.Teacher;
import com.hnv.racodesk.teacher.repository.TeacherRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
@Transactional(readOnly = true)
public class ClassServiceImpl implements ClassService {

    private static final Map<String, String> SORTABLE = Map.of(
            "code", "code", "startDate", "startDate", "endDate", "endDate",
            "maxStudents", "maxStudents", "confirmedCount", "confirmedCount",
            "courseName", "course.name", "teacherName", "teacher.fullName");
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Order.desc("startDate"), Sort.Order.desc("id"));
    private static final DateTimeFormatter HHMM = DateTimeFormatter.ofPattern("HH:mm");
    private static final Set<RegistrationStatus> ACTIVE = EnumSet.of(RegistrationStatus.PENDING, RegistrationStatus.CONFIRMED);
    private static final Set<RegistrationStatus> ROSTER =
            EnumSet.of(RegistrationStatus.PENDING, RegistrationStatus.CONFIRMED, RegistrationStatus.COMPLETED);

    private final ClassRepository classRepository;
    private final CourseRepository courseRepository;
    private final TeacherRepository teacherRepository;
    private final RoomRepository roomRepository;
    private final RegistrationRepository registrationRepository;
    private final ScheduleCalculator scheduleCalculator;
    private final Clock clock;

    // ------------------------------------------------------------------ đọc

    @Override
    public Page<ClassDto> search(ClassSearchRequest f, Pageable pageable) {
        LocalDate today = LocalDate.now(clock);
        Specification<ClassEntity> spec = SpecUtils.allOf(
                ClassSpecification.keyword(f.getKeyword()),
                ClassSpecification.course(f.getCourseId()),
                ClassSpecification.teacher(f.getTeacherId()),
                ClassSpecification.room(f.getRoomId()),
                ClassSpecification.language(f.getLanguageId()),
                ClassSpecification.open(f.getIsOpen()),
                ClassSpecification.status(f.getStatus(), today),
                ClassSpecification.schedule(f.getDaysOfWeek(), f.getTimeOfDay()));
        return classRepository.findAll(spec, SortUtils.sanitize(pageable, SORTABLE, DEFAULT_SORT))
                .map(c -> toDto(c, today, null));
    }

    @Override
    public ClassDto getById(Long id) {
        return toDto(load(id), LocalDate.now(clock), null);
    }

    @Override
    public List<ClassStudentDto> students(Long id) {
        if (!classRepository.existsById(id)) throw notFound();
        return registrationRepository.findByClassAndStatuses(id, ROSTER).stream().map(ClassStudentDto::from).toList();
    }

    @Override
    public List<ClassDto> openClassesOfCourse(Long courseId, Long studentId) {
        if (courseRepository.findById(courseId).isEmpty()) throw notFound();
        LocalDate today = LocalDate.now(clock);
        List<ClassEntity> classes = classRepository
                .findByCourseIdAndOpenTrueAndStartDateAfterOrderByStartDateAscIdAsc(courseId, today);
        Map<Long, RegistrationStatus> mine = new HashMap<>();
        if (studentId != null && !classes.isEmpty()) {
            for (ClassRegistrationStatus r : registrationRepository.findStatuses(
                    studentId, classes.stream().map(ClassEntity::getId).toList(), ACTIVE)) {
                mine.put(r.getClassId(), r.getStatus());
            }
        }
        return classes.stream().map(c -> toDto(c, today, mine.get(c.getId()))).toList();
    }

    @Override
    public List<ConflictDto> checkConflicts(ConflictCheckRequest r) {
        Course course = courseRepository.findById(r.getCourseId()).orElseThrow(ClassServiceImpl::notFound);
        Teacher teacher = teacherRepository.findById(r.getTeacherId()).orElseThrow(ClassServiceImpl::notFound);
        Room room = roomRepository.findById(r.getRoomId()).orElseThrow(ClassServiceImpl::notFound);
        Set<DayOfWeekVn> days = toDays(r.getDaysOfWeek());
        LocalDate end = scheduleCalculator.computeEndDate(r.getStartDate(), days, course.getTotalSessions());
        return findConflicts(r.getClassId() == null ? 0L : r.getClassId(), teacher, room, r.getStartDate(), end, days,
                new TimeRange(r.getStartTime(), r.getEndTime()));
    }

    // ------------------------------------------------------------------ ghi

    @Override
    @Transactional
    public ClassDto create(ClassRequest r) {
        ClassEntity c = new ClassEntity();
        apply(c, r, true);
        return save(c);
    }

    @Override
    @Transactional
    public ClassDto update(Long id, ClassRequest r) {
        ClassEntity c = load(id);
        if (r.getVersion() != null && !r.getVersion().equals(c.getVersion())) {
            throw new BusinessException(ErrorCode.CONCURRENT_UPDATE);
        }
        apply(c, r, false);
        return save(c);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        ClassEntity c = classRepository.findById(id).orElseThrow(ClassServiceImpl::notFound);
        if (registrationRepository.countByClazzId(id) > 0) {
            throw new BusinessException(ErrorCode.CLASS_HAS_REGISTRATIONS);
        }
        classRepository.delete(c);
        classRepository.flush();
    }

    @Override
    @Transactional
    public ClassDto setOpen(Long id, boolean open) {
        ClassEntity c = load(id);
        c.setOpen(open);
        classRepository.flush();
        return toDto(c, LocalDate.now(clock), null);
    }

    // ------------------------------------------------------------------ nội bộ

    private ClassDto save(ClassEntity c) {
        classRepository.saveAndFlush(c); // lỗi ràng buộc DB được GlobalExceptionHandler map theo tên
        return toDto(load(c.getId()), LocalDate.now(clock), null);
    }

    /** Dùng chung cho tạo / sửa. Khóa giảng viên rồi phòng (luôn theo thứ tự này để tránh deadlock). */
    private void apply(ClassEntity c, ClassRequest r, boolean creating) {
        Course course = courseRepository.findById(r.getCourseId()).orElseThrow(ClassServiceImpl::notFound);
        Teacher teacher = teacherRepository.findByIdForUpdate(r.getTeacherId()).orElseThrow(ClassServiceImpl::notFound);
        Room room = roomRepository.findByIdForUpdate(r.getRoomId()).orElseThrow(ClassServiceImpl::notFound);
        boolean changingTeacher = creating || !teacher.getId().equals(c.getTeacher().getId());
        if (!teacher.isActive() && changingTeacher) {
            throw new BusinessException(ErrorCode.TEACHER_INACTIVE);
        }
        Long selfId = creating ? 0L : c.getId();

        if (classRepository.existsByCodeAndIdNot(r.getCode(), selfId)) {
            throw new BusinessException(ErrorCode.CLASS_CODE_EXISTS);
        }
        if (!room.isOnline() && r.getMaxStudents() > room.getCapacity()) {
            throw new BusinessException(ErrorCode.MAX_EXCEEDS_ROOM,
                    "Sĩ số tối đa vượt sức chứa " + room.getName() + " (" + room.getCapacity() + " chỗ)");
        }
        Set<DayOfWeekVn> days = toDays(r.getDaysOfWeek());
        if (!days.contains(DayOfWeekVn.from(r.getStartDate().getDayOfWeek()))) {
            throw new BusinessException(ErrorCode.START_DATE_NOT_ON_SCHEDULE);
        }

        if (!creating) {
            if (r.getMaxStudents() < c.getConfirmedCount()) {
                throw new BusinessException(ErrorCode.MAX_BELOW_CONFIRMED);
            }
            boolean hasStudents = c.getConfirmedCount() > 0
                    || registrationRepository.countByClazzIdAndStatus(c.getId(), RegistrationStatus.PENDING) > 0;
            if (hasStudents && scheduleChanged(c, r, days)) {
                throw new BusinessException(ErrorCode.CLASS_LOCKED_FIELDS);
            }
        }

        LocalDate end = scheduleCalculator.computeEndDate(r.getStartDate(), days, course.getTotalSessions());
        List<ConflictDto> conflicts = findConflicts(selfId, teacher, room, r.getStartDate(), end, days,
                new TimeRange(r.getStartTime(), r.getEndTime()));
        if (!conflicts.isEmpty()) {
            ConflictDto first = conflicts.get(0);
            throw new BusinessException("TEACHER".equals(first.getType())
                    ? ErrorCode.TEACHER_SCHEDULE_CONFLICT : ErrorCode.ROOM_SCHEDULE_CONFLICT,
                    first.getMessage(), conflicts);
        }

        c.setCode(r.getCode());
        c.setCourse(course);
        c.setTeacher(teacher);
        c.setRoom(room);
        c.setStartDate(r.getStartDate());
        c.setEndDate(end);
        c.setMaxStudents(r.getMaxStudents());
        c.getSchedules().clear();
        classRepository.flush();
        days.stream().sorted(Comparator.comparingInt(DayOfWeekVn::getCode)).forEach(d -> {
            ClassSchedule s = new ClassSchedule();
            s.setDayOfWeek(d);
            s.setStartTime(r.getStartTime());
            s.setEndTime(r.getEndTime());
            c.addSchedule(s);
        });
    }

    private boolean scheduleChanged(ClassEntity c, ClassRequest r, Set<DayOfWeekVn> days) {
        Set<DayOfWeekVn> old = c.getSchedules().stream().map(ClassSchedule::getDayOfWeek).collect(Collectors.toSet());
        boolean sameTime = c.getSchedules().stream()
                .allMatch(s -> s.getStartTime().equals(r.getStartTime()) && s.getEndTime().equals(r.getEndTime()));
        return !c.getCourse().getId().equals(r.getCourseId()) || !c.getStartDate().equals(r.getStartDate())
                || !old.equals(days) || !sameTime;
    }

    /** Trùng giảng viên và trùng phòng (phòng online được bỏ qua). Giáp ranh giờ không tính là trùng. */
    private List<ConflictDto> findConflicts(Long excludeId, Teacher teacher, Room room, LocalDate start, LocalDate end,
                                            Set<DayOfWeekVn> days, TimeRange time) {
        List<ConflictDto> result = new ArrayList<>();
        collect(result, "TEACHER", classRepository.findTeacherCandidates(teacher.getId(), excludeId, start, end),
                days, time, "giảng viên " + teacher.getFullName(), "chọn giảng viên khác");
        if (!room.isOnline()) {
            collect(result, "ROOM", classRepository.findRoomCandidates(room.getId(), excludeId, start, end),
                    days, time, room.getName(), "chọn phòng khác");
        }
        return result;
    }

    private void collect(List<ConflictDto> out, String type, List<ClassEntity> candidates, Set<DayOfWeekVn> days,
                         TimeRange time, String subject, String hint) {
        for (ClassEntity other : candidates) {
            other.getSchedules().stream()
                    .filter(s -> days.contains(s.getDayOfWeek())
                            && time.overlaps(new TimeRange(s.getStartTime(), s.getEndTime())))
                    .min(Comparator.comparingInt(s -> s.getDayOfWeek().getCode()))
                    .ifPresent(s -> out.add(new ConflictDto(type, other.getId(), other.getCode(),
                            s.getDayOfWeek().getCode(), s.getDayOfWeek().getLabel(), s.getStartTime(), s.getEndTime(),
                            "Trùng lịch " + subject + " với lớp " + other.getCode() + " (" + describe(other)
                                    + "). Đổi lịch hoặc " + hint + ".")));
        }
    }

    private static String describe(ClassEntity c) {
        String d = c.getSchedules().stream().map(ClassSchedule::getDayOfWeek)
                .sorted(Comparator.comparingInt(DayOfWeekVn::getCode)).map(DayOfWeekVn::getLabel)
                .collect(Collectors.joining("-"));
        ClassSchedule s = c.getSchedules().get(0);
        return d + ", " + s.getStartTime().format(HHMM) + "-" + s.getEndTime().format(HHMM);
    }

    private static Set<DayOfWeekVn> toDays(Set<Integer> codes) {
        return codes.stream().map(DayOfWeekVn::fromCode).collect(Collectors.toSet());
    }

    private ClassEntity load(Long id) {
        return classRepository.findWithDetailsById(id).orElseThrow(ClassServiceImpl::notFound);
    }

    private ClassDto toDto(ClassEntity c, LocalDate today, RegistrationStatus mine) {
        ClassStatus status = c.getStartDate().isAfter(today) ? ClassStatus.UPCOMING
                : c.getEndDate().isBefore(today) ? ClassStatus.ENDED : ClassStatus.ONGOING;
        boolean accepting = c.isOpen() && status == ClassStatus.UPCOMING && c.getConfirmedCount() < c.getMaxStudents();
        return ClassDto.from(c, status, accepting, mine);
    }

    private static BusinessException notFound() {
        return new BusinessException(ErrorCode.NOT_FOUND, "Không tìm thấy lớp học, khóa học, giảng viên hoặc phòng");
    }
}
