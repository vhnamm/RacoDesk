package com.hnv.racodesk.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Số phải là bội số của value (vd: học phí là bội số của 1.000). null được coi là hợp lệ (dùng kèm @NotNull). */
@Documented
@Constraint(validatedBy = MultipleOfValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface MultipleOf {
    long value();

    String message() default "Giá trị phải là bội số của {value}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
