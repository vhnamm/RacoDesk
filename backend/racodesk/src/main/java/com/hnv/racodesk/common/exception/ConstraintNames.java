package com.hnv.racodesk.common.exception;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.hibernate.exception.ConstraintViolationException;

/** Đọc tên constraint của DB từ DataIntegrityViolationException. */
public final class ConstraintNames {

    public static final String USERS_EMAIL = "uk_users_email";
    public static final String USERS_PHONE = "uk_users_phone";
    public static final String USERS_CODE = "uk_users_code";
    public static final String TEACHERS_EMAIL = "uk_teachers_email";
    public static final String FK_CLASSES_TEACHER = "fk_classes_teacher";
    public static final String COURSES_CODE = "uk_courses_code";
    public static final String CLASSES_CODE = "uk_classes_code";
    public static final String REGISTRATION_ACTIVE = "uk_registrations_active";
    public static final String REGISTRATION_CODE = "uk_registrations_code";
    public static final String CLASSES_COUNT = "chk_classes_count";
    public static final String FK_REGISTRATIONS_CLASS = "fk_registrations_class";
    public static final String FK_CLASSES_COURSE = "fk_classes_course";

    private static final Pattern MYSQL_KEY = Pattern.compile("for key '([^']+)'");
    private static final Pattern MYSQL_CHECK = Pattern.compile("[Cc]heck constraint '([^']+)'");

    private ConstraintNames() {}

    /** Trả tên constraint (chữ thường, không có tiền tố bảng), hoặc null nếu không xác định được. */
    public static String of(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof ConstraintViolationException cve && cve.getConstraintName() != null) {
                return normalize(cve.getConstraintName());
            }
            String msg = t.getMessage();
            if (msg != null) {
                Matcher m = MYSQL_KEY.matcher(msg);
                if (m.find()) return normalize(m.group(1));
                m = MYSQL_CHECK.matcher(msg);
                if (m.find()) return normalize(m.group(1));
            }
            if (t.getCause() == t) break;
        }
        return null;
    }

    private static String normalize(String name) {
        int dot = name.lastIndexOf('.');
        return (dot >= 0 ? name.substring(dot + 1) : name).toLowerCase(Locale.ROOT);
    }
}
