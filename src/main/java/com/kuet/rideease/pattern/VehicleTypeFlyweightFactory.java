package com.kuet.rideease.pattern;

import com.kuet.rideease.entity.VehicleType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;

// PATTERN: Flyweight - Shares immutable VehicleTypeInfo metadata objects (label, seats, icon text) across all fare estimates and ride views without allocating duplicates.
@Component
public class VehicleTypeFlyweightFactory {

    private final Map<VehicleType, VehicleTypeInfo> cache = new EnumMap<>(VehicleType.class);

    public VehicleTypeFlyweightFactory() {
        cache.put(VehicleType.BIKE, new VehicleTypeInfo(
                VehicleType.BIKE,
                "Bike",
                1,
                "Two-Wheeler",
                "Quick solo ride through city traffic"
        ));
        cache.put(VehicleType.CAR, new VehicleTypeInfo(
                VehicleType.CAR,
                "Car",
                4,
                "Sedan Car",
                "Comfortable ride for up to 4 passengers"
        ));
    }

    public VehicleTypeInfo getVehicleTypeInfo(VehicleType type) {
        if (type == null) {
            throw new IllegalArgumentException("Please select a vehicle type.");
        }
        return cache.get(type);
    }
}
