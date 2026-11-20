package com.kuet.rideease.entity;

public enum VehicleType {
    BIKE("Bike"),
    CAR("Car");

    private final String friendlyText;

    VehicleType(String friendlyText) {
        this.friendlyText = friendlyText;
    }

    public String getFriendlyText() {
        return friendlyText;
    }
}
