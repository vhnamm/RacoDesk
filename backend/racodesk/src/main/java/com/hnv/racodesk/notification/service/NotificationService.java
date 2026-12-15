package com.hnv.racodesk.notification.service;

import com.hnv.racodesk.notification.dto.NotificationDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NotificationService {
    /** Mới nhất trước. Chỉ dùng page/size của pageable, thứ tự sắp xếp cố định. */
    Page<NotificationDto> getNotifications(Pageable pageable);
}
