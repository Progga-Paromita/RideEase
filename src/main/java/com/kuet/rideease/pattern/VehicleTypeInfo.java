package com.kuet.rideease.pattern;

import com.kuet.rideease.entity.VehicleType;

public record VehicleTypeInfo(
        VehicleType type,
        String label,
        int defaultSeats,
        String iconText,
        String description
) {
}
