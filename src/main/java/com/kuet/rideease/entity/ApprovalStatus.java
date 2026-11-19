package com.kuet.rideease.entity;

public enum ApprovalStatus {
    PENDING("Under review"),
    APPROVED("Approved"),
    REJECTED("Not approved");

    private final String friendlyText;

    ApprovalStatus(String friendlyText) {
        this.friendlyText = friendlyText;
    }

    public String getFriendlyText() {
        return friendlyText;
    }
}
