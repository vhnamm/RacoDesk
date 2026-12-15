package com.hnv.racodesk.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import com.hnv.racodesk.notification.entity.Notification;
import java.time.LocalDateTime;

/** isNew: đăng trong vòng 7 ngày gần đây. */
@Getter
@AllArgsConstructor
public class NotificationDto {

    private Long id;

    private String title;

    private String content;

    private LocalDateTime publishedAt;

    private Boolean isNew;

    public static NotificationDto from(Notification n, boolean isNew) {
        return new NotificationDto(n.getId(), n.getTitle(), n.getContent(), n.getPublishedAt(), isNew);
    }
}
