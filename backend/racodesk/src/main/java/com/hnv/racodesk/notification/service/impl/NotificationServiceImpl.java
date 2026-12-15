package com.hnv.racodesk.notification.service.impl;

import com.hnv.racodesk.notification.dto.NotificationDto;
import com.hnv.racodesk.notification.repository.NotificationRepository;
import com.hnv.racodesk.notification.service.NotificationService;
import java.time.Clock;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {
    private static final int NEW_WITHIN_DAYS = 7;

    private final NotificationRepository notificationRepository;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationDto> getNotifications(Pageable pageable) {
        // Bỏ qua tham số sort của client để không lộ tên cột / gây lỗi; luôn mới nhất trước.
        Pageable fixed = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by(Sort.Direction.DESC, "publishedAt", "id"));
        LocalDate newFrom = LocalDate.now(clock).minusDays(NEW_WITHIN_DAYS);
        return notificationRepository.findAll(fixed)
                .map(n -> NotificationDto.from(n, !n.getPublishedAt().toLocalDate().isBefore(newFrom)));
    }
}
