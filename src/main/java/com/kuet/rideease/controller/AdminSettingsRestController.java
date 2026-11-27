package com.kuet.rideease.controller;

import com.kuet.rideease.dto.PricingSettingsDto;
import com.kuet.rideease.dto.StatisticsDto;
import com.kuet.rideease.service.PricingService;
import com.kuet.rideease.service.StatisticsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AdminSettingsRestController {

    private final PricingService pricingService;
    private final StatisticsService statisticsService;

    @GetMapping("/pricing-settings")
    public ResponseEntity<PricingSettingsDto> getPricingSettings() {
        return ResponseEntity.ok(pricingService.getPricingSettings());
    }

    @PutMapping("/pricing-settings")
    public ResponseEntity<PricingSettingsDto> updatePricingSettings(
            @Valid @RequestBody PricingSettingsDto.Request request) {
        return ResponseEntity.ok(pricingService.updatePricingSettings(request));
    }

    @GetMapping("/statistics")
    public ResponseEntity<StatisticsDto> getStatistics() {
        return ResponseEntity.ok(statisticsService.getDashboardStatistics());
    }
}
