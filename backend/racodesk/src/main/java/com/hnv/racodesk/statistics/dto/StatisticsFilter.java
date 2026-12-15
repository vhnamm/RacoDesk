package com.hnv.racodesk.statistics.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class StatisticsFilter {

    private Long languageId;

    private Long levelId;

    private LocalDate startFrom;

    private LocalDate startTo;
}
