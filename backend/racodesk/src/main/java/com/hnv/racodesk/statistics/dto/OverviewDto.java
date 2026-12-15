package com.hnv.racodesk.statistics.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 4 KPI. fillRate có trọng số (D10): tổng đã xác nhận / tổng sĩ số tối đa; không có lớp nào thì 0. */
@Getter
@AllArgsConstructor
public class OverviewDto {

    private long confirmedStudents;

    private long pendingRegistrations;

    private long acceptingClasses;

    private double fillRate;

    private long totalClasses;
}
