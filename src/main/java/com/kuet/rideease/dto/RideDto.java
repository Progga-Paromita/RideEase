package com.kuet.rideease.dto;

import com.kuet.rideease.entity.RideStatus;
import com.kuet.rideease.entity.VehicleType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RideDto {
    private Long id;
    private Long passengerId;
    private String passengerName;
    private String passengerPhone;
    private Long driverId;
    private String driverName;
    private String driverPhone;
    private String vehicleModel;
    private String plateNumber;
    private Long pickupPlaceId;
    private String pickupPlaceName;
    private Long dropoffPlaceId;
    private String dropoffPlaceName;
    private VehicleType vehicleType;
    private String vehicleLabel;
    private BigDecimal distanceKm;
    private BigDecimal fare;
    private BigDecimal commissionAmount;
    private BigDecimal driverEarning;
    private RideStatus status;
    private String statusText;
    private String cancelReason;
    private boolean paid;
    private boolean rated;
    private Integer ratingStars;
    private String ratingComment;
    private LocalDateTime requestedAt;
    private LocalDateTime acceptedAt;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    private LocalDateTime cancelledAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateRequest {
        @NotNull(message = "Please choose a pickup place.")
        private Long pickupPlaceId;

        @NotNull(message = "Please choose a drop-off place.")
        private Long dropoffPlaceId;

        @NotNull(message = "Please select a vehicle type.")
        private VehicleType vehicleType;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StatusUpdateRequest {
        @NotNull(message = "Please provide the new trip status.")
        private RideStatus status;

        @Size(max = 500, message = "Cancellation reason must be at most 500 characters.")
        private String reason;
    }
}
