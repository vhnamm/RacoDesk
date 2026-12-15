package com.hnv.racodesk.course.specification;

import com.hnv.racodesk.clazz.entity.ClassEntity;
import com.hnv.racodesk.common.specification.SpecUtils;
import com.hnv.racodesk.course.entity.Course;
import com.hnv.racodesk.course.entity.CourseFormat;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

/** Mỗi phương thức trả null khi tham số rỗng (bỏ qua khi ghép). */
public final class CourseSpecification {

    private CourseSpecification() {
    }

    /** Tên hoặc mã khóa. */
    public static Specification<Course> keyword(String kw) {
        if (!StringUtils.hasText(kw)) return null;
        return (root, q, cb) -> cb.or(
                SpecUtils.containsIgnoreCase(cb, root.get("name"), kw),
                SpecUtils.containsIgnoreCase(cb, root.get("code"), kw));
    }

    public static Specification<Course> language(Long languageId) {
        return languageId == null ? null
                : (root, q, cb) -> cb.equal(root.get("level").get("language").get("id"), languageId);
    }

    public static Specification<Course> level(Long levelId) {
        return levelId == null ? null : (root, q, cb) -> cb.equal(root.get("level").get("id"), levelId);
    }

    public static Specification<Course> durationMonths(Integer months) {
        return months == null ? null : (root, q, cb) -> cb.equal(root.get("durationMonths"), months);
    }

    public static Specification<Course> format(CourseFormat format) {
        return format == null ? null : (root, q, cb) -> cb.equal(root.get("format"), format);
    }

    public static Specification<Course> feeBetween(BigDecimal min, BigDecimal max) {
        if (min == null && max == null) return null;
        return (root, q, cb) -> min == null ? cb.lessThanOrEqualTo(root.<BigDecimal>get("fee"), max)
                : max == null ? cb.greaterThanOrEqualTo(root.<BigDecimal>get("fee"), min)
                : cb.between(root.<BigDecimal>get("fee"), min, max);
    }

    /** Khóa có ít nhất một lớp đang nhận đăng ký (exists subquery, không nhân bản dòng). */
    public static Specification<Course> hasAcceptingClass(Boolean required, LocalDate today) {
        if (!Boolean.TRUE.equals(required)) return null;
        return (root, q, cb) -> {
            Subquery<Long> sub = q.subquery(Long.class);
            Root<ClassEntity> c = sub.from(ClassEntity.class);
            sub.select(c.get("id")).where(
                    cb.equal(c.get("course"), root),
                    cb.isTrue(c.get("open")),
                    cb.greaterThan(c.<LocalDate>get("startDate"), today),
                    cb.lessThan(c.<Integer>get("confirmedCount"), c.<Integer>get("maxStudents")));
            return cb.exists(sub);
        };
    }
}
