package com.kuet.rideease.entity;

public enum PaymentStatus {
    PAID("Paid");

    private final String friendlyText;

    PaymentStatus(String friendlyText) {
        this.friendlyText = friendlyText;
    }

    public String getFriendlyText() {
        return friendlyText;
    }
}
