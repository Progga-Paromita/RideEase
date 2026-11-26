package com.kuet.rideease.service;

import com.kuet.rideease.dto.FareEstimateDto;
import com.kuet.rideease.dto.PricingSettingsDto;
import com.kuet.rideease.entity.Place;
import com.kuet.rideease.entity.PricingSettings;
import com.kuet.rideease.exception.UnprocessableRequestException;
import com.kuet.rideease.pattern.*;
import com.kuet.rideease.repository.PricingSettingsRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class PricingService {

    private final PricingSettingsRepository pricingSettingsRepository;
    private final PlaceService placeService;
    private final DistanceService distanceService;
    private final FareCalculatorFactory fareCalculatorFactory;
    private final VehicleTypeFlyweightFactory vehicleTypeFlyweightFactory;

    @PostConstruct
    public void initCache() {
        pricingSettingsRepository.findFirstByOrderByIdAsc().ifPresent(settings ->
                PricingSettingsCache.getInstance().refresh(
                        settings.getBaseFare(),
                        settings.getBikePerKm(),
                        settings.getCarPerKm(),
                        settings.getCommissionPercent()
                )
        );
    }

    @Transactional(readOnly = true)
    public PricingSettingsDto getPricingSettings() {
        PricingSettings settings = getOrCreateEntity();
        PricingSettingsCache.getInstance().refresh(
                settings.getBaseFare(),
                settings.getBikePerKm(),
                settings.getCarPerKm(),
                settings.getCommissionPercent()
        );
        return toDto(settings);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public PricingSettingsDto updatePricingSettings(PricingSettingsDto.Request request) {
        PricingSettings settings = getOrCreateEntity();
        settings.setBaseFare(request.getBaseFare().setScale(2, RoundingMode.HALF_UP));
        settings.setBikePerKm(request.getBikePerKm().setScale(2, RoundingMode.HALF_UP));
        settings.setCarPerKm(request.getCarPerKm().setScale(2, RoundingMode.HALF_UP));
        settings.setCommissionPercent(request.getCommissionPercent().setScale(2, RoundingMode.HALF_UP));
        settings.setUpdatedAt(LocalDateTime.now());
        PricingSettings saved = pricingSettingsRepository.save(settings);

        PricingSettingsCache.getInstance().refresh(
                saved.getBaseFare(),
                saved.getBikePerKm(),
                saved.getCarPerKm(),
                saved.getCommissionPercent()
        );
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public FareEstimateDto estimateFare(FareEstimateDto.Request request) {
        if (request.getPickupPlaceId().equals(request.getDropoffPlaceId())) {
            throw new UnprocessableRequestException("Pickup and drop-off cannot be the same place.");
        }
        Place pickup = placeService.getPlaceEntityById(request.getPickupPlaceId());
        Place dropoff = placeService.getPlaceEntityById(request.getDropoffPlaceId());

        BigDecimal distanceKm = distanceService.calculateDistanceKm(
                pickup.getLatitude(), pickup.getLongitude(),
                dropoff.getLatitude(), dropoff.getLongitude()
        );
        PricingSettingsCache.Snapshot snapshot = PricingSettingsCache.getInstance().getSnapshot();
        BigDecimal estimatedFare = fareCalculatorFactory
                .getCalculator(request.getVehicleType())
                .calculateFare(distanceKm, snapshot);

        VehicleTypeInfo info = vehicleTypeFlyweightFactory.getVehicleTypeInfo(request.getVehicleType());

        return FareEstimateDto.builder()
                .pickupPlaceId(pickup.getId())
                .pickupPlaceName(pickup.getName())
                .dropoffPlaceId(dropoff.getId())
                .dropoffPlaceName(dropoff.getName())
                .vehicleType(request.getVehicleType())
                .vehicleLabel(info.label())
                .vehicleIcon(info.iconText())
                .defaultSeats(info.defaultSeats())
                .distanceKm(distanceKm)
                .estimatedFare(estimatedFare)
                .build();
    }

    private PricingSettings getOrCreateEntity() {
        return pricingSettingsRepository.findFirstByOrderByIdAsc()
                .orElseGet(() -> pricingSettingsRepository.save(PricingSettings.builder()
                        .baseFare(new BigDecimal("30.00"))
                        .bikePerKm(new BigDecimal("12.00"))
                        .carPerKm(new BigDecimal("25.00"))
                        .commissionPercent(new BigDecimal("15.00"))
                        .updatedAt(LocalDateTime.now())
                        .build()));
    }

    private PricingSettingsDto toDto(PricingSettings settings) {
        return PricingSettingsDto.builder()
                .id(settings.getId())
                .baseFare(settings.getBaseFare())
                .bikePerKm(settings.getBikePerKm())
                .carPerKm(settings.getCarPerKm())
                .commissionPercent(settings.getCommissionPercent())
                .updatedAt(settings.getUpdatedAt())
                .build();
    }
}
