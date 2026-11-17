package com.kuet.rideease.pattern;

import com.kuet.rideease.entity.Ride;

// PATTERN: Bridge - Decouples ride event notification abstractions (Accepted, Completed, Cancelled) from delivery channel implementations (InAppChannel, SmsLogChannel).
public abstract class RideNotification {

    protected final NotificationChannel channel;

    protected RideNotification(NotificationChannel channel) {
        this.channel = channel;
    }

    public abstract void notifyPassenger(Ride ride);
}
