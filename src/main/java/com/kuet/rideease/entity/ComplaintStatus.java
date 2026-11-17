package com.kuet.rideease.entity;

public enum ComplaintStatus {
    OPEN("Open"),
    RESOLVED("Resolved");

    private final String friendlyText;

    ComplaintStatus(String friendlyText) {
        this.friendlyText = friendlyText;
    }

    public String getFriendlyText() {
        return friendlyText;
    }
}
