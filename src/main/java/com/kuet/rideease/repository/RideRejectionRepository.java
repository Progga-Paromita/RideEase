package com.kuet.rideease.repository;

import com.kuet.rideease.entity.RideRejection;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RideRejectionRepository extends JpaRepository<RideRejection, Long> {
    boolean existsByRideIdAndDriverId(Long rideId, Long driverId);
}
