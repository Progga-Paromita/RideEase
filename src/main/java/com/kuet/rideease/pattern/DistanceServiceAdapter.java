package com.kuet.rideease.pattern;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

// PATTERN: Adapter - Adapts LegacyGeoCalculator (array-based meter calculation) to our clean DistanceService interface returning BigDecimal kilometers.
@Component
@RequiredArgsConstructor
public class DistanceServiceAdapter implements DistanceService {

    private final LegacyGeoCalculator legacyGeoCalculator;

    @Override
    public BigDecimal calculateDistanceKm(double pickupLat, double pickupLon, double dropoffLat, double dropoffLon) {
        double meters = legacyGeoCalculator.computeSphericalMeters(
                new double[]{pickupLat, pickupLon},
                new double[]{dropoffLat, dropoffLon}
        );
        return BigDecimal.valueOf(meters / 1000.0).setScale(2, RoundingMode.HALF_UP);
    }
}
