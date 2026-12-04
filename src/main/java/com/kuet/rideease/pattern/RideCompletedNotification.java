package com.kuet.rideease.pattern;

import com.kuet.rideease.entity.Ride;

public class RideCompletedNotification extends RideNotification {

    public RideCompletedNotification(NotificationChannel channel) {
        super(channel);
    }

    @Override
    public void notifyPassenger(Ride ride) {
        String message = String.format("Your trip to %s is complete. Total fare: Tk %s.",
                ride.getDropoffPlace().getName(),
                ride.getFare().toPlainString());
        channel.send(ride.getPassenger(), message);
    }
}
