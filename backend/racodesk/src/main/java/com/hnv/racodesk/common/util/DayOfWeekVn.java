package com.hnv.racodesk.common.util;

import java.time.DayOfWeek;
import lombok.Getter;

/** Thứ trong tuần kiểu Việt Nam: Thứ 2 = 2 ... Thứ 7 = 7, Chủ nhật = 8. */
@Getter
public enum DayOfWeekVn {
    MONDAY(2, DayOfWeek.MONDAY),
    TUESDAY(3, DayOfWeek.TUESDAY),
    WEDNESDAY(4, DayOfWeek.WEDNESDAY),
    THURSDAY(5, DayOfWeek.THURSDAY),
    FRIDAY(6, DayOfWeek.FRIDAY),
    SATURDAY(7, DayOfWeek.SATURDAY),
    SUNDAY(8, DayOfWeek.SUNDAY);

    private final int code;
    private final DayOfWeek javaDay;

    DayOfWeekVn(int code, DayOfWeek javaDay) {
        this.code = code;
        this.javaDay = javaDay;
    }

    /** Nhãn hiển thị: T2..T7, CN. */
    public String getLabel() {
        return this == SUNDAY ? "CN" : "T" + code;
    }

    public static DayOfWeekVn fromCode(int code) {
        for (DayOfWeekVn d : values()) {
            if (d.code == code) return d;
        }
        throw new IllegalArgumentException("Thứ không hợp lệ: " + code);
    }

    public static DayOfWeekVn from(DayOfWeek d) {
        for (DayOfWeekVn v : values()) {
            if (v.javaDay == d) return v;
        }
        throw new IllegalArgumentException("Thứ không hợp lệ: " + d);
    }
}
