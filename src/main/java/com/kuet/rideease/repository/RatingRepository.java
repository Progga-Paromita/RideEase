package com.kuet.rideease.repository;

import com.kuet.rideease.entity.Rating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RatingRepository extends JpaRepository<Rating, Long> {
    Optional<Rating> findByRideId(Long rideId);

    boolean existsByRideId(Long rideId);

    List<Rating> findByDriverIdOrderByCreatedAtDesc(Long driverId);

    @Query("SELECT COALESCE(AVG(r.stars), 0) FROM Rating r WHERE r.driver.id = :driverId")
    Double getAverageStarsByDriverId(@Param("driverId") Long driverId);
}
