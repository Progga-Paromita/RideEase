package com.kuet.rideease.pattern;

import com.kuet.rideease.entity.Ride;

public class RideAcceptedNotification extends RideNotification {

    public RideAcceptedNotification(NotificationChannel channel) {
        super(channel);
    }

    @Override
    public void notifyPassenger(Ride ride) {
        String driverName = ride.getDriver() != null ? ride.getDriver().getName() : "A driver";
        String message = String.format("%s accepted your trip from %s to %s.",
                driverName,
                ride.getPickupPlace().getName(),
                ride.getDropoffPlace().getName());
        channel.send(ride.getPassenger(), message);
    }
}
