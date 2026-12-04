package com.kuet.rideease.dto;

import com.kuet.rideease.entity.ApprovalStatus;
import com.kuet.rideease.entity.VehicleType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DriverDto {
    private Long id;
    private Long userId;
    private String name;
    private String email;
    private String phone;
    private boolean userActive;
    private String licenseNumber;
    private String nationalId;
    private ApprovalStatus approvalStatus;
    private String approvalStatusText;
    private String rejectionReason;
    private boolean online;
    private String vehicleModel;
    private String plateNumber;
    private Integer seatCount;
    private VehicleType vehicleType;
    private String vehicleLabel;
    private double averageRating;
    private LocalDateTime createdAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ApprovalRequest {
        @NotNull(message = "Please specify an approval decision.")
        private ApprovalStatus status;

        @Size(max = 500, message = "Reason must be at most 500 characters.")
        private String reason;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AvailabilityRequest {
        @NotNull(message = "Please specify online availability.")
        private Boolean online;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EarningsSummary {
        private Long driverProfileId;
        private Long driverUserId;
        private int completedTripsCount;
        private BigDecimal totalGrossFare;
        private BigDecimal totalPlatformCommission;
        private BigDecimal totalAmountKept;
        private double averageRating;
        private List<RideDto> completedTrips;
        private List<RatingDto> recentReviews;
    }
}
