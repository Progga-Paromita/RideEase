package com.kuet.rideease.repository;

import com.kuet.rideease.entity.FavoriteLocation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FavoriteLocationRepository extends JpaRepository<FavoriteLocation, Long> {
    List<FavoriteLocation> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<FavoriteLocation> findByIdAndUserId(Long id, Long userId);

    boolean existsByUserIdAndPlaceId(Long userId, Long placeId);
}
