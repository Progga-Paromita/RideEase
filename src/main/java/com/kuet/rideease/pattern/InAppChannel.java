package com.kuet.rideease.pattern;

import com.kuet.rideease.entity.Notification;
import com.kuet.rideease.entity.User;
import com.kuet.rideease.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class InAppChannel implements NotificationChannel {

    private final NotificationRepository notificationRepository;

    @Override
    public void send(User recipient, String message) {
        if (recipient == null) {
            return;
        }
        notificationRepository.save(Notification.builder()
                .user(recipient)
                .message(message)
                .readFlag(false)
                .createdAt(LocalDateTime.now())
                .build());
    }
}
