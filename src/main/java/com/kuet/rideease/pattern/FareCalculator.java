package com.kuet.rideease.pattern;

import java.math.BigDecimal;

public interface FareCalculator {
    BigDecimal calculateFare(BigDecimal distanceKm, PricingSettingsCache.Snapshot pricing);
}
