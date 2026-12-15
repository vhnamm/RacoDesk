package com.hnv.racodesk.notification.controller;

import com.hnv.racodesk.common.response.ApiResponse;
import com.hnv.racodesk.notification.dto.NotificationDto;
import com.hnv.racodesk.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService notificationService;

    /** Card Thông báo ở Trang chủ (cần đăng nhập). */
    @GetMapping
    public ResponseEntity<ApiResponse<Page<NotificationDto>>> getNotifications(Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(notificationService.getNotifications(pageable)));
    }
}
