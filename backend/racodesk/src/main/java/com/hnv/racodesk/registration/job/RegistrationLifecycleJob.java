package com.hnv.racodesk.registration.job;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Hằng ngày 00:05 (và một lần khi khởi động để bù ngày server tắt). Idempotent:
 * 1. PENDING của lớp đã đến ngày khai giảng → CANCELLED (D7).
 * 2. CONFIRMED của lớp đã kết thúc → COMPLETED (confirmedCount giữ nguyên, D2).
 * 3. UPDATE hàng loạt không qua @Version nên tăng version của các lớp bị ảnh hưởng để màn hình đang mở phải tải lại.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RegistrationLifecycleJob {

    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final Clock clock;

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        try {
            run();
        } catch (RuntimeException e) {
            log.error("Job vòng đời đơn đăng ký (khi khởi động) lỗi", e);
        }
    }

    @Scheduled(cron = "0 5 0 * * *", zone = "Asia/Ho_Chi_Minh")
    public void scheduled() {
        run();
    }

    public void run() {
        LocalDate today = LocalDate.now(clock);
        LocalDateTime now = LocalDateTime.now(clock);
        tx.executeWithoutResult(status -> {
            List<Long> classIds = jdbc.queryForList("""
                    select distinct r.class_id from registrations r join classes c on c.id = r.class_id
                    where (r.status = 'PENDING' and c.start_date <= ?) or (r.status = 'CONFIRMED' and c.end_date < ?)
                    """, Long.class, today, today);
            if (classIds.isEmpty()) return;
            int cancelled = jdbc.update("""
                    update registrations r join classes c on c.id = r.class_id
                    set r.status = 'CANCELLED', r.cancelled_at = ?, r.version = r.version + 1
                    where r.status = 'PENDING' and c.start_date <= ?
                    """, now, today);
            int completed = jdbc.update("""
                    update registrations r join classes c on c.id = r.class_id
                    set r.status = 'COMPLETED', r.version = r.version + 1
                    where r.status = 'CONFIRMED' and c.end_date < ?
                    """, today);
            String in = String.join(",", classIds.stream().map(String::valueOf).toList());
            jdbc.update("update classes set version = version + 1 where id in (" + in + ")");
            log.info("Job vòng đời: hủy {} đơn chờ quá hạn, hoàn thành {} đơn, cập nhật {} lớp",
                    cancelled, completed, classIds.size());
        });
    }
}
