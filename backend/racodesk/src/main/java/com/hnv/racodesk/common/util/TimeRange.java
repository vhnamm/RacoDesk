package com.hnv.racodesk.common.util;

import java.time.LocalTime;

public record TimeRange(LocalTime start, LocalTime end) {

    /** Giáp ranh (18:30–20:30 và 20:30–22:00) KHÔNG tính là trùng. */
    public boolean overlaps(TimeRange other) {
        return start.isBefore(other.end) && other.start.isBefore(end);
    }
}
