package com.kuet.rideease.pattern;

import com.kuet.rideease.entity.VehicleType;
import org.springframework.stereotype.Component;

// PATTERN: Factory - Creates the appropriate FareCalculator implementation for Bike or Car without exposing concrete calculator classes to callers.
@Component
public class FareCalculatorFactory {

    private final FareCalculator bikeCalculator = new BikeFareCalculator();
    private final FareCalculator carCalculator = new CarFareCalculator();

    public FareCalculator getCalculator(VehicleType vehicleType) {
        if (vehicleType == null) {
            throw new IllegalArgumentException("Please choose a vehicle type.");
        }
        return switch (vehicleType) {
            case BIKE -> bikeCalculator;
            case CAR -> carCalculator;
        };
    }
}
