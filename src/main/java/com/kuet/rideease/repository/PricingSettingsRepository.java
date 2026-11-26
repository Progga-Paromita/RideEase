package com.kuet.rideease.repository;

import com.kuet.rideease.entity.PricingSettings;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PricingSettingsRepository extends JpaRepository<PricingSettings, Long> {
    Optional<PricingSettings> findFirstByOrderByIdAsc();
}
