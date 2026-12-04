package com.kuet.rideease.pattern;

import java.math.BigDecimal;

public interface DistanceService {
    BigDecimal calculateDistanceKm(double pickupLat, double pickupLon, double dropoffLat, double dropoffLon);
}
