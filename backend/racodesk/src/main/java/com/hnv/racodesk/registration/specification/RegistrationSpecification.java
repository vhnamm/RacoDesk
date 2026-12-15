package com.hnv.racodesk.registration.specification;

import com.hnv.racodesk.common.specification.SpecUtils;
import com.hnv.racodesk.registration.entity.Registration;
import com.hnv.racodesk.registration.entity.RegistrationStatus;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

public final class RegistrationSpecification {

    private RegistrationSpecification() {
    }

    public static Specification<Registration> status(RegistrationStatus status) {
        return status == null ? null : (root, q, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<Registration> clazz(Long classId) {
        return classId == null ? null : (root, q, cb) -> cb.equal(root.get("clazz").get("id"), classId);
    }

    /** Mã đơn, mã lớp, hoặc mã / tên / email / SĐT học viên. */
    public static Specification<Registration> keyword(String kw) {
        if (!StringUtils.hasText(kw)) return null;
        return (root, q, cb) -> cb.or(
                SpecUtils.containsIgnoreCase(cb, root.get("code"), kw),
                SpecUtils.containsIgnoreCase(cb, root.get("clazz").get("code"), kw),
                SpecUtils.containsIgnoreCase(cb, root.get("student").get("code"), kw),
                SpecUtils.containsIgnoreCase(cb, root.get("student").get("fullName"), kw),
                SpecUtils.containsIgnoreCase(cb, root.get("student").get("email"), kw),
                SpecUtils.containsIgnoreCase(cb, root.get("student").get("phone"), kw));
    }
}
