package com.kuet.rideease.repository;

import com.kuet.rideease.entity.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {
    boolean existsByPlateNumberIgnoreCase(String plateNumber);
}
