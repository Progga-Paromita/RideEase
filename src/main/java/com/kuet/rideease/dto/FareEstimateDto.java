package com.kuet.rideease.dto;

import com.kuet.rideease.entity.VehicleType;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FareEstimateDto {
    private Long pickupPlaceId;
    private String pickupPlaceName;
    private Long dropoffPlaceId;
    private String dropoffPlaceName;
    private VehicleType vehicleType;
    private String vehicleLabel;
    private String vehicleIcon;
    private int defaultSeats;
    private BigDecimal distanceKm;
    private BigDecimal estimatedFare;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Request {
        @NotNull(message = "Please select a pickup place.")
        private Long pickupPlaceId;

        @NotNull(message = "Please select a drop-off place.")
        private Long dropoffPlaceId;

        @NotNull(message = "Please choose a vehicle type.")
        private VehicleType vehicleType;
    }
}
