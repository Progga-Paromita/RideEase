package com.kuet.rideease.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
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
public class PricingSettingsDto {
    private Long id;
    private BigDecimal baseFare;
    private BigDecimal bikePerKm;
    private BigDecimal carPerKm;
    private BigDecimal commissionPercent;
    private LocalDateTime updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Request {
        @NotNull(message = "Please enter the base fare.")
        @DecimalMin(value = "0.0", message = "Base fare cannot be negative.")
        private BigDecimal baseFare;

        @NotNull(message = "Please enter the price per km for Bike.")
        @DecimalMin(value = "0.01", message = "Bike price per km must be greater than zero.")
        private BigDecimal bikePerKm;

        @NotNull(message = "Please enter the price per km for Car.")
        @DecimalMin(value = "0.01", message = "Car price per km must be greater than zero.")
        private BigDecimal carPerKm;

        @NotNull(message = "Please enter the platform commission percentage.")
        @DecimalMin(value = "0.0", message = "Commission percentage cannot be negative.")
        @DecimalMax(value = "90.0", message = "Commission percentage cannot exceed 90%.")
        private BigDecimal commissionPercent;
    }
}
