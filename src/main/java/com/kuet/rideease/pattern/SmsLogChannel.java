package com.kuet.rideease.pattern;

import com.kuet.rideease.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SmsLogChannel implements NotificationChannel {

    private final MessageSender messageSender;

    @Override
    public void send(User recipient, String message) {
        if (recipient == null) {
            return;
        }
        messageSender.sendMessage(recipient.getPhone(), message);
    }
}
