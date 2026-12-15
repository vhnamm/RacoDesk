package com.hnv.racodesk.studenthome.service.impl;

import com.hnv.racodesk.clazz.dto.ScheduleDto;
import com.hnv.racodesk.clazz.entity.ClassEntity;
import com.hnv.racodesk.clazz.entity.ClassSchedule;
import com.hnv.racodesk.clazz.entity.ClassStatus;
import com.hnv.racodesk.common.exception.BusinessException;
import com.hnv.racodesk.common.util.ScheduleCalculator;
import com.hnv.racodesk.registration.entity.Registration;
import com.hnv.racodesk.registration.entity.RegistrationStatus;
import com.hnv.racodesk.registration.repository.RegistrationRepository;
import com.hnv.racodesk.studenthome.dto.DayScheduleDto;
import com.hnv.racodesk.studenthome.dto.SessionDto;
import com.hnv.racodesk.studenthome.dto.StudentClassDto;
import com.hnv.racodesk.studenthome.dto.SummaryDto;
import com.hnv.racodesk.studenthome.service.StudentHomeService;
import com.hnv.racodesk.user.repository.UserRepository;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudentHomeServiceImpl implements StudentHomeService {

    private static final LocalDate FAR_PAST = LocalDate.of(1900, 1, 1);
    private static final LocalDate FAR_FUTURE = LocalDate.of(9999, 12, 31);
    private static final Set<RegistrationStatus> CONFIRMED = EnumSet.of(RegistrationStatus.CONFIRMED);
    private static final Set<RegistrationStatus> COMPLETED = EnumSet.of(RegistrationStatus.COMPLETED);
    private static final Set<RegistrationStatus> SCHEDULED = EnumSet.of(RegistrationStatus.CONFIRMED, RegistrationStatus.COMPLETED);

    private final RegistrationRepository registrationRepository;
    private final UserRepository userRepository;
    private final ScheduleCalculator scheduleCalculator;
    private final Clock clock;

    @Override
    public SummaryDto summary(Long studentId) {
        LocalDate today = LocalDate.now(clock);
        LocalDateTime now = LocalDateTime.now(clock);
        List<ClassEntity> classes = registrationRepository.findForHome(studentId, CONFIRMED, today, FAR_FUTURE)
                .stream().map(Registration::getClazz).toList();
        LocalDate monday = today.with(DayOfWeek.MONDAY);
        int thisWeek = classes.stream().mapToInt(c -> sessions(c, monday, monday.plusDays(6)).size()).sum();
        SessionDto next = classes.stream()
                .flatMap(c -> sessions(c, today, c.getEndDate()).stream())
                .filter(s -> LocalDateTime.of(s.getDate(), s.getEndTime()).isAfter(now))
                .min(Comparator.comparing(SessionDto::getDate).thenComparing(SessionDto::getStartTime)).orElse(null);
        String name = userRepository.findById(studentId).map(u -> u.getFullName()).orElse("");
        return new SummaryDto(name, thisWeek, classes.size(), next);
    }

    @Override
    public List<StudentClassDto> classes(Long studentId, String tab) {
        LocalDate today = LocalDate.now(clock);
        List<Registration> regs = switch (tab == null ? "ONGOING" : tab.toUpperCase()) {
            case "ONGOING" -> registrationRepository.findForHome(studentId, CONFIRMED, today, FAR_FUTURE);
            case "COMPLETED" -> registrationRepository.findForHome(studentId, COMPLETED, FAR_PAST, FAR_FUTURE);
            default -> throw BusinessException.validation("tab", "tab chỉ nhận ONGOING hoặc COMPLETED");
        };
        LocalDateTime now = LocalDateTime.now(clock);
        return regs.stream().map(r -> toDto(r, today, now)).toList();
    }

    @Override
    public List<DayScheduleDto> schedule(Long studentId, String month) {
        YearMonth ym;
        try {
            ym = YearMonth.parse(month);
        } catch (DateTimeParseException | NullPointerException e) {
            throw BusinessException.validation("month", "month phải có dạng yyyy-MM, ví dụ 2026-12");
        }
        YearMonth current = YearMonth.from(LocalDate.now(clock));
        if (ym.isBefore(current.minusMonths(12)) || ym.isAfter(current.plusMonths(12))) {
            throw BusinessException.validation("month", "Chỉ xem được lịch trong khoảng 12 tháng trước/sau tháng hiện tại");
        }
        LocalDate from = ym.atDay(1);
        LocalDate to = ym.atEndOfMonth();
        TreeMap<LocalDate, List<SessionDto>> byDay = new TreeMap<>();
        for (Registration r : registrationRepository.findForHome(studentId, SCHEDULED, from, to)) {
            for (SessionDto s : sessions(r.getClazz(), from, to)) {
                byDay.computeIfAbsent(s.getDate(), d -> new java.util.ArrayList<>()).add(s);
            }
        }
        return byDay.entrySet().stream()
                .map(e -> new DayScheduleDto(e.getKey(),
                        e.getValue().stream().sorted(Comparator.comparing(SessionDto::getStartTime)).toList()))
                .toList();
    }

    private List<SessionDto> sessions(ClassEntity c, LocalDate from, LocalDate to) {
        return scheduleCalculator.sessionsBetween(c, from, to).stream()
                .map(s -> new SessionDto(s.date(), s.startTime(), s.endTime(), s.classCode(),
                        c.getCourse().getName(), s.roomName()))
                .toList();
    }

    private StudentClassDto toDto(Registration r, LocalDate today, LocalDateTime now) {
        ClassEntity c = r.getClazz();
        ClassStatus status = c.getStartDate().isAfter(today) ? ClassStatus.UPCOMING
                : c.getEndDate().isBefore(today) ? ClassStatus.ENDED : ClassStatus.ONGOING;
        int total = c.getCourse().getTotalSessions();
        return new StudentClassDto(r.getId(), c.getId(), c.getCode(), c.getCourse().getName(),
                c.getCourse().getLevel().getLanguage().getName(), c.getCourse().getLevel().getName(),
                c.getTeacher().getFullName(), c.getRoom().getName(), c.getStartDate(), c.getEndDate(), status,
                c.getSchedules().stream().sorted(Comparator.comparingInt((ClassSchedule s) -> s.getDayOfWeek().getCode()))
                        .map(ScheduleDto::from).collect(Collectors.toList()),
                r.getStatus() == RegistrationStatus.COMPLETED ? total : scheduleCalculator.completedSessions(c, now),
                total);
    }
}
