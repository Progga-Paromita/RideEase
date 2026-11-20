package com.kuet.rideease.repository;

import com.kuet.rideease.entity.ApprovalStatus;
import com.kuet.rideease.entity.DriverProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DriverProfileRepository extends JpaRepository<DriverProfile, Long> {
    Optional<DriverProfile> findByUserId(Long userId);

    boolean existsByLicenseNumberIgnoreCase(String licenseNumber);

    boolean existsByNationalIdIgnoreCase(String nationalId);

    List<DriverProfile> findByApprovalStatusOrderByCreatedAtDesc(ApprovalStatus status);

    List<DriverProfile> findAllByOrderByCreatedAtDesc();

    long countByApprovalStatus(ApprovalStatus status);
}
