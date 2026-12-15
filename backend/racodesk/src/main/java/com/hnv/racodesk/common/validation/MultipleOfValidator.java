package com.hnv.racodesk.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.math.BigDecimal;

public class MultipleOfValidator implements ConstraintValidator<MultipleOf, BigDecimal> {
    private BigDecimal step;

    @Override
    public void initialize(MultipleOf annotation) {
        this.step = BigDecimal.valueOf(annotation.value());
    }

    @Override
    public boolean isValid(BigDecimal value, ConstraintValidatorContext context) {
        return value == null || value.remainder(step).signum() == 0;
    }
}
