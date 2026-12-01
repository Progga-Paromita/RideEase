package com.kuet.rideease.pattern;

import com.kuet.rideease.entity.Ride;

public class RideCancelledNotification extends RideNotification {

    public RideCancelledNotification(NotificationChannel channel) {
        super(channel);
    }

    @Override
    public void notifyPassenger(Ride ride) {
        String reasonPart = (ride.getCancelReason() != null && !ride.getCancelReason().isBlank())
                ? " Reason: " + ride.getCancelReason()
                : "";
        String message = String.format("Your trip from %s to %s was cancelled.%s",
                ride.getPickupPlace().getName(),
                ride.getDropoffPlace().getName(),
                reasonPart);
        channel.send(ride.getPassenger(), message);
    }
}
