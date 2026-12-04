package com.kuet.rideease.service;

import com.kuet.rideease.dto.StatisticsDto;
import com.kuet.rideease.entity.ApprovalStatus;
import com.kuet.rideease.entity.ComplaintStatus;
import com.kuet.rideease.entity.RideStatus;
import com.kuet.rideease.entity.RoleName;
import com.kuet.rideease.repository.ComplaintRepository;
import com.kuet.rideease.repository.DriverProfileRepository;
import com.kuet.rideease.repository.RideRepository;
import com.kuet.rideease.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StatisticsService {

    private final RideRepository rideRepository;
    private final UserRepository userRepository;
    private final DriverProfileRepository driverProfileRepository;
    private final ComplaintRepository complaintRepository;

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public StatisticsDto getDashboardStatistics() {
        return StatisticsDto.builder()
                .totalPlatformIncome(rideRepository.sumPlatformCommissionCompleted().setScale(2, RoundingMode.HALF_UP))
                .totalGrossFare(rideRepository.sumGrossFareCompleted().setScale(2, RoundingMode.HALF_UP))
                .tripsHappeningNow(rideRepository.countByStatusIn(List.of(RideStatus.ACCEPTED, RideStatus.IN_TRANSIT)))
                .completedTrips(rideRepository.countByStatus(RideStatus.COMPLETED))
                .cancelledTrips(rideRepository.countByStatus(RideStatus.CANCELLED))
                .pendingTrips(rideRepository.countByStatus(RideStatus.PENDING))
                .totalPassengers(userRepository.countByRoleName(RoleName.ROLE_PASSENGER))
                .totalDrivers(userRepository.countByRoleName(RoleName.ROLE_DRIVER))
                .pendingDriverApplications(driverProfileRepository.countByApprovalStatus(ApprovalStatus.PENDING))
                .openComplaints(complaintRepository.countByStatus(ComplaintStatus.OPEN))
                .build();
    }
}
