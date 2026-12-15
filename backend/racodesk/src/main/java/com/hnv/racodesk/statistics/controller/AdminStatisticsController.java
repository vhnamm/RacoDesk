package com.hnv.racodesk.statistics.controller;

import com.hnv.racodesk.common.response.ApiResponse;
import com.hnv.racodesk.statistics.dto.ClassStatDto;
import com.hnv.racodesk.statistics.dto.OverviewDto;
import com.hnv.racodesk.statistics.dto.StatisticsFilter;
import com.hnv.racodesk.statistics.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/statistics")
@PreAuthorize("hasRole('STAFF')")
@RequiredArgsConstructor
public class AdminStatisticsController {
    private final StatisticsService statisticsService;

    @GetMapping("/overview")
    public ResponseEntity<ApiResponse<OverviewDto>> overview(StatisticsFilter filter) {
        return ResponseEntity.ok(ApiResponse.ok(statisticsService.overview(filter)));
    }

    @GetMapping("/classes")
    public ResponseEntity<ApiResponse<Page<ClassStatDto>>> classes(StatisticsFilter filter, Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(statisticsService.classes(filter, pageable)));
    }
}
