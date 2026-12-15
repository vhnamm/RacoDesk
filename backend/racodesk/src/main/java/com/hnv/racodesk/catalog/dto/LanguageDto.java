package com.hnv.racodesk.catalog.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class LanguageDto {

    private Long id;

    private String code;

    private String name;

    private List<LevelDto> levels;
}
