package com.hnv.racodesk.notification.repository;

import com.hnv.racodesk.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {}
