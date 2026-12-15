package com.hnv.racodesk.clazz.specification;

import com.hnv.racodesk.clazz.entity.ClassEntity;
import com.hnv.racodesk.clazz.entity.ClassSchedule;
import com.hnv.racodesk.clazz.entity.ClassStatus;
import com.hnv.racodesk.clazz.entity.TimeOfDay;
import com.hnv.racodesk.common.specification.SpecUtils;
import com.hnv.racodesk.common.util.DayOfWeekVn;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

/** Mỗi phương thức trả null khi tham số rỗng (bỏ qua khi ghép). */
public final class ClassSpecification {

    private static final LocalTime NOON = LocalTime.of(12, 0);
    private static final LocalTime EVENING = LocalTime.of(18, 0);

    private ClassSpecification() {
    }

    /** Mã lớp, tên khóa hoặc tên giảng viên. */
    public static Specification<ClassEntity> keyword(String kw) {
        if (!StringUtils.hasText(kw)) return null;
        return (root, q, cb) -> cb.or(
                SpecUtils.containsIgnoreCase(cb, root.get("code"), kw),
                SpecUtils.containsIgnoreCase(cb, root.get("course").get("name"), kw),
                SpecUtils.containsIgnoreCase(cb, root.get("teacher").get("fullName"), kw));
    }

    public static Specification<ClassEntity> course(Long id) {
        return id == null ? null : (root, q, cb) -> cb.equal(root.get("course").get("id"), id);
    }

    public static Specification<ClassEntity> teacher(Long id) {
        return id == null ? null : (root, q, cb) -> cb.equal(root.get("teacher").get("id"), id);
    }

    public static Specification<ClassEntity> room(Long id) {
        return id == null ? null : (root, q, cb) -> cb.equal(root.get("room").get("id"), id);
    }

    public static Specification<ClassEntity> language(Long id) {
        return id == null ? null
                : (root, q, cb) -> cb.equal(root.get("course").get("level").get("language").get("id"), id);
    }

    public static Specification<ClassEntity> open(Boolean open) {
        return open == null ? null : (root, q, cb) -> cb.equal(root.get("open"), open);
    }

    /** Trạng thái suy ra từ ngày: sắp khai giảng / đang học / đã kết thúc. */
    public static Specification<ClassEntity> status(ClassStatus status, LocalDate today) {
        if (status == null) return null;
        return (root, q, cb) -> switch (status) {
            case UPCOMING -> cb.greaterThan(root.<LocalDate>get("startDate"), today);
            case ONGOING -> cb.and(cb.lessThanOrEqualTo(root.<LocalDate>get("startDate"), today),
                    cb.greaterThanOrEqualTo(root.<LocalDate>get("endDate"), today));
            case ENDED -> cb.lessThan(root.<LocalDate>get("endDate"), today);
        };
    }

    /** Lớp có buổi học vào một trong các thứ đã chọn và/hoặc vào buổi sáng/chiều/tối. */
    public static Specification<ClassEntity> schedule(List<Integer> days, TimeOfDay timeOfDay) {
        boolean hasDays = days != null && !days.isEmpty();
        if (!hasDays && timeOfDay == null) return null;
        return (root, q, cb) -> {
            Subquery<Long> sub = q.subquery(Long.class);
            Root<ClassSchedule> s = sub.from(ClassSchedule.class);
            List<Predicate> ps = new java.util.ArrayList<>();
            ps.add(cb.equal(s.get("clazz"), root));
            if (hasDays) {
                ps.add(s.get("dayOfWeek").in(days.stream().map(DayOfWeekVn::fromCode).toList()));
            }
            if (timeOfDay != null) {
                switch (timeOfDay) {
                    case MORNING -> ps.add(cb.lessThan(s.<LocalTime>get("startTime"), NOON));
                    case AFTERNOON -> {
                        ps.add(cb.greaterThanOrEqualTo(s.<LocalTime>get("startTime"), NOON));
                        ps.add(cb.lessThan(s.<LocalTime>get("startTime"), EVENING));
                    }
                    case EVENING -> ps.add(cb.greaterThanOrEqualTo(s.<LocalTime>get("startTime"), EVENING));
                }
            }
            sub.select(s.get("id")).where(ps.toArray(new Predicate[0]));
            return cb.exists(sub);
        };
    }
}
