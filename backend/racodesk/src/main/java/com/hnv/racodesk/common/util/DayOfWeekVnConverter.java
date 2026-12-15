package com.hnv.racodesk.common.util;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class DayOfWeekVnConverter implements AttributeConverter<DayOfWeekVn, Integer> {
    @Override
    public Integer convertToDatabaseColumn(DayOfWeekVn attribute) {
        return attribute == null ? null : attribute.getCode();
    }

    @Override
    public DayOfWeekVn convertToEntityAttribute(Integer dbData) {
        return dbData == null ? null : DayOfWeekVn.fromCode(dbData);
    }
}
