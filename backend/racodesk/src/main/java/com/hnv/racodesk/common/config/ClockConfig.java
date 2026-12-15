package com.hnv.racodesk.common.config;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

/** Mọi phép so sánh ngày dùng bean Clock này (cấm LocalDate.now() không tham số). */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock(@Value("${app.zone:Asia/Ho_Chi_Minh}") String zone,
                       @Value("${app.fixed-date:}") String fixedDate) {
        ZoneId zoneId = ZoneId.of(zone);
        if (StringUtils.hasText(fixedDate)) {
            return Clock.fixed(LocalDate.parse(fixedDate).atTime(LocalTime.of(8, 0)).atZone(zoneId).toInstant(), zoneId);
        }
        return Clock.system(zoneId);
    }
}
