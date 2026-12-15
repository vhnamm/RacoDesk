package com.hnv.racodesk.user.specification;

import com.hnv.racodesk.common.specification.SpecUtils;
import com.hnv.racodesk.user.entity.Role;
import com.hnv.racodesk.user.entity.User;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

public final class StudentSpecification {

    private StudentSpecification() {
    }

    public static Specification<User> isStudent() {
        return (root, q, cb) -> cb.equal(root.get("role"), Role.STUDENT);
    }

    /** Mã, họ tên, email hoặc SĐT. */
    public static Specification<User> keyword(String kw) {
        if (!StringUtils.hasText(kw)) return null;
        return (root, q, cb) -> cb.or(
                SpecUtils.containsIgnoreCase(cb, root.get("code"), kw),
                SpecUtils.containsIgnoreCase(cb, root.get("fullName"), kw),
                SpecUtils.containsIgnoreCase(cb, root.get("email"), kw),
                SpecUtils.containsIgnoreCase(cb, root.get("phone"), kw));
    }
}
