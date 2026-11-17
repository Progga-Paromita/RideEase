package com.kuet.rideease.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatisticsDto {
    private BigDecimal totalPlatformIncome;
    private BigDecimal totalGrossFare;
    private long tripsHappeningNow;
    private long completedTrips;
    private long cancelledTrips;
    private long pendingTrips;
    private long totalPassengers;
    private long totalDrivers;
    private long pendingDriverApplications;
    private long openComplaints;
}
