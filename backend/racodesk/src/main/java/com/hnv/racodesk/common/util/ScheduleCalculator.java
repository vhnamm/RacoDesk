package com.hnv.racodesk.common.util;

import com.hnv.racodesk.clazz.entity.ClassEntity;
import com.hnv.racodesk.clazz.entity.ClassSchedule;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class ScheduleCalculator {

    /** Một buổi học cụ thể. */
    public record Session(LocalDate date, LocalTime startTime, LocalTime endTime,
                          String classCode, String roomName) {}

    /** Đi từ start, đếm các ngày thuộc days đến đủ totalSessions; trả ngày của buổi cuối. */
    public LocalDate computeEndDate(LocalDate start, Set<DayOfWeekVn> days, int totalSessions) {
        if (days == null || days.isEmpty()) throw new IllegalArgumentException("Chưa chọn thứ học");
        if (totalSessions < 1) throw new IllegalArgumentException("Số buổi phải >= 1");
        LocalDate d = start;
        int count = 0;
        while (true) {
            if (days.contains(DayOfWeekVn.from(d.getDayOfWeek())) && ++count == totalSessions) {
                return d;
            }
            d = d.plusDays(1);
        }
    }

    /** Các buổi học của lớp trong [from, to] (đã giới hạn trong [startDate, endDate] của lớp). */
    public List<Session> sessionsBetween(ClassEntity c, LocalDate from, LocalDate to) {
        LocalDate lo = from.isAfter(c.getStartDate()) ? from : c.getStartDate();
        LocalDate hi = to.isBefore(c.getEndDate()) ? to : c.getEndDate();
        List<Session> result = new ArrayList<>();
        for (LocalDate d = lo; !d.isAfter(hi); d = d.plusDays(1)) {
            DayOfWeekVn day = DayOfWeekVn.from(d.getDayOfWeek());
            for (ClassSchedule s : c.getSchedules()) {
                if (s.getDayOfWeek() == day) {
                    result.add(new Session(d, s.getStartTime(), s.getEndTime(),
                            c.getCode(), c.getRoom().getName()));
                }
            }
        }
        result.sort((a, b) -> a.date().equals(b.date())
                ? a.startTime().compareTo(b.startTime()) : a.date().compareTo(b.date()));
        return result;
    }

    /** Số buổi có (ngày + giờ kết thúc) <= now, tối đa bằng totalSessions của khóa. */
    public int completedSessions(ClassEntity c, LocalDateTime now) {
        long done = sessionsBetween(c, c.getStartDate(), c.getEndDate()).stream()
                .filter(s -> !LocalDateTime.of(s.date(), s.endTime()).isAfter(now))
                .count();
        return (int) Math.min(done, c.getCourse().getTotalSessions());
    }

    public boolean overlaps(TimeRange a, TimeRange b) {
        return a.overlaps(b);
    }
}
