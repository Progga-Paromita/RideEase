package com.kuet.rideease.pattern;

import org.springframework.stereotype.Component;

@Component
public class LegacyGeoCalculator {

    private static final double EARTH_RADIUS_METERS = 6_371_000.0;

    public double computeSphericalMeters(double[] originCoords, double[] destinationCoords) {
        double lat1Rad = Math.toRadians(originCoords[0]);
        double lat2Rad = Math.toRadians(destinationCoords[0]);
        double deltaLat = Math.toRadians(destinationCoords[0] - originCoords[0]);
        double deltaLon = Math.toRadians(destinationCoords[1] - originCoords[1]);

        double a = Math.sin(deltaLat / 2) * Math.sin(deltaLat / 2)
                + Math.cos(lat1Rad) * Math.cos(lat2Rad)
                * Math.sin(deltaLon / 2) * Math.sin(deltaLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_METERS * c;
    }
}
