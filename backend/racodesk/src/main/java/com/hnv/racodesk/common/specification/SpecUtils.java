package com.hnv.racodesk.common.specification;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import java.util.Locale;

public final class SpecUtils {

    private static final char ESCAPE = '\\';

    private SpecUtils() {}

    /** lower(path) LIKE %kw% — trim, escape % _ \ . Trả null khi từ khóa rỗng. */
    public static Predicate containsIgnoreCase(CriteriaBuilder cb, Expression<String> path, String keyword) {
        if (keyword == null || keyword.isBlank()) return null;
        String pattern = "%" + escapeLike(keyword.trim().toLowerCase(Locale.ROOT)) + "%";
        return cb.like(cb.lower(path), pattern, ESCAPE);
    }

    /** Ghép AND các Specification, bỏ qua phần tử null (Specification.allOf của Spring Data 4 không nhận null). */
    @SafeVarargs
    public static <T> Specification<T> allOf(Specification<T>... specs) {
        Specification<T> result = (root, query, cb) -> cb.conjunction();
        for (Specification<T> s : specs) {
            if (s != null) result = result.and(s);
        }
        return result;
    }

    public static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
