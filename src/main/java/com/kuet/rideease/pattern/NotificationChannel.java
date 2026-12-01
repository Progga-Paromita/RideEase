package com.kuet.rideease.pattern;

import com.kuet.rideease.entity.User;

public interface NotificationChannel {
    void send(User recipient, String message);
}
