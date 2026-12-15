package com.hnv.racodesk.teacher.specification;

import com.hnv.racodesk.common.specification.SpecUtils;
import com.hnv.racodesk.teacher.entity.Teacher;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

/** Mỗi phương thức trả null khi tham số rỗng (bỏ qua khi ghép). */
public final class TeacherSpecification {

    private TeacherSpecification() {
    }

    /** Tên, email hoặc số điện thoại. */
    public static Specification<Teacher> keyword(String kw) {
        if (!StringUtils.hasText(kw)) return null;
        return (root, q, cb) -> cb.or(
                SpecUtils.containsIgnoreCase(cb, root.get("fullName"), kw),
                SpecUtils.containsIgnoreCase(cb, root.get("email"), kw),
                SpecUtils.containsIgnoreCase(cb, root.get("phone"), kw));
    }

    public static Specification<Teacher> active(Boolean active) {
        return active == null ? null : (root, q, cb) -> cb.equal(root.get("active"), active);
    }
}
