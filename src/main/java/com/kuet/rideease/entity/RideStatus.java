package com.kuet.rideease.entity;

public enum RideStatus {
    PENDING("Waiting for a driver"),
    ACCEPTED("Driver accepted"),
    IN_TRANSIT("On the trip"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    private final String friendlyText;

    RideStatus(String friendlyText) {
        this.friendlyText = friendlyText;
    }

    public String getFriendlyText() {
        return friendlyText;
    }
}
