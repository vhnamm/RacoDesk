package com.hnv.racodesk.statistics.service.impl;

import com.hnv.racodesk.common.exception.BusinessException;
import com.hnv.racodesk.common.utils.SortUtils;
import com.hnv.racodesk.statistics.dto.ClassStatDto;
import com.hnv.racodesk.statistics.dto.ClassStatRow;
import com.hnv.racodesk.statistics.dto.OverviewDto;
import com.hnv.racodesk.statistics.dto.StatisticsFilter;
import com.hnv.racodesk.statistics.repository.StatisticsRepository;
import com.hnv.racodesk.statistics.service.StatisticsService;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StatisticsServiceImpl implements StatisticsService {

    private static final Map<String, String> SORTABLE = Map.of(
            "fillRate", "fillRate", "startDate", "startDate", "pending", "pending", "confirmed", "confirmed",
            "maxStudents", "maxStudents", "courseName", "courseName", "classCode", "classCode");
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Order.desc("fillRate"), Sort.Order.asc("classCode"));

    private final StatisticsRepository statisticsRepository;
    private final Clock clock;

    @Override
    public OverviewDto overview(StatisticsFilter f) {
        List<ClassStatRow> rows = load(f);
        LocalDate today = LocalDate.now(clock);
        long confirmed = rows.stream().mapToLong(ClassStatRow::getConfirmed).sum();
        long pending = rows.stream().mapToLong(ClassStatRow::getPending).sum();
        long max = rows.stream().mapToLong(ClassStatRow::getMaxStudents).sum();
        long accepting = rows.stream()
                .filter(r -> r.getOpen() && r.getStartDate().isAfter(today) && r.getConfirmed() < r.getMaxStudents()).count();
        double fill = max == 0 ? 0 : Math.round(confirmed * 1000.0 / max) / 10.0;
        return new OverviewDto(confirmed, pending, accepting, fill, rows.size());
    }

    /** Số lớp ít (vài trăm) nên lọc bằng SQL rồi sắp xếp / phân trang trong bộ nhớ (tỷ lệ lấp đầy là giá trị tính). */
    @Override
    public Page<ClassStatDto> classes(StatisticsFilter f, Pageable pageable) {
        Pageable safe = SortUtils.sanitize(pageable, SORTABLE, DEFAULT_SORT);
        Comparator<ClassStatDto> cmp = null;
        for (Sort.Order o : safe.getSort()) {
            Comparator<ClassStatDto> c = switch (o.getProperty()) {
                case "fillRate" -> Comparator.comparingDouble(ClassStatDto::getFillRate);
                case "startDate" -> Comparator.comparing(ClassStatDto::getStartDate);
                case "pending" -> Comparator.comparingLong(ClassStatDto::getPending);
                case "confirmed" -> Comparator.comparingInt(ClassStatDto::getConfirmed);
                case "maxStudents" -> Comparator.comparingInt(ClassStatDto::getMaxStudents);
                case "courseName" -> Comparator.comparing(ClassStatDto::getCourseName);
                default -> Comparator.comparing(ClassStatDto::getClassCode);
            };
            if (o.isDescending()) c = c.reversed();
            cmp = cmp == null ? c : cmp.thenComparing(c);
        }
        List<ClassStatDto> all = load(f).stream().map(ClassStatDto::from)
                .sorted(cmp == null ? Comparator.comparing(ClassStatDto::getClassCode) : cmp).toList();
        int from = (int) Math.min(safe.getOffset(), all.size());
        int to = Math.min(from + safe.getPageSize(), all.size());
        return new PageImpl<>(all.subList(from, to), safe, all.size());
    }

    private List<ClassStatRow> load(StatisticsFilter f) {
        if (f.getStartFrom() != null && f.getStartTo() != null && f.getStartFrom().isAfter(f.getStartTo())) {
            throw BusinessException.validation("startFrom", "Ngày bắt đầu từ không được sau ngày đến");
        }
        return statisticsRepository.classStats(f.getLanguageId(), f.getLevelId(), f.getStartFrom(), f.getStartTo());
    }
}
