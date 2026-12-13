package com.example.codematch.notification;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

interface NotificationRepository extends JpaRepository<Notification, Long> {
    boolean existsByUserIdAndOtherId(long userId, long otherId);

    List<Notification> findTop20ByUserIdOrderByIdDesc(long userId);
}
