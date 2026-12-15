package com.hnv.racodesk.registration.repository;

/** Số đơn theo học viên: tổng và số đang học (CONFIRMED). */
public interface StudentCount {
    Long getStudentId();

    long getTotal();

    Long getActive();
}
