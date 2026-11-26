package com.kuet.rideease.pattern;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class BikeFareCalculator implements FareCalculator {

    @Override
    public BigDecimal calculateFare(BigDecimal distanceKm, PricingSettingsCache.Snapshot pricing) {
        return pricing.baseFare()
                .add(distanceKm.multiply(pricing.bikePerKm()))
                .setScale(2, RoundingMode.HALF_UP);
    }
}
