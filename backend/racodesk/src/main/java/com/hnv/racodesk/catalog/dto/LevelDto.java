package com.hnv.racodesk.catalog.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import com.hnv.racodesk.catalog.entity.Level;

@Getter
@AllArgsConstructor
public class LevelDto {

    private Long id;

    private String name;

    private int sortOrder;

    public static LevelDto from(Level l) {
        return new LevelDto(l.getId(), l.getName(), l.getSortOrder());
    }
}
