package com.hnv.racodesk.statistics.service;

import com.hnv.racodesk.statistics.dto.ClassStatDto;
import com.hnv.racodesk.statistics.dto.OverviewDto;
import com.hnv.racodesk.statistics.dto.StatisticsFilter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface StatisticsService {

    OverviewDto overview(StatisticsFilter filter);

    Page<ClassStatDto> classes(StatisticsFilter filter, Pageable pageable);
}
