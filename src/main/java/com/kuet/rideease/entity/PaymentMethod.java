package com.kuet.rideease.entity;

public enum PaymentMethod {
    CASH("Cash");

    private final String friendlyText;

    PaymentMethod(String friendlyText) {
        this.friendlyText = friendlyText;
    }

    public String getFriendlyText() {
        return friendlyText;
    }
}
