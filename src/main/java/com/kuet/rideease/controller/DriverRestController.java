package com.kuet.rideease.controller;

import com.kuet.rideease.dto.DriverDto;
import com.kuet.rideease.dto.RatingDto;
import com.kuet.rideease.service.DriverService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/drivers")
@RequiredArgsConstructor
public class DriverRestController {

    private final DriverService driverService;

    @GetMapping
    public ResponseEntity<List<DriverDto>> getAllDrivers() {
        return ResponseEntity.ok(driverService.getAllDrivers());
    }

    @GetMapping("/{id}")
    public ResponseEntity<DriverDto> getDriverById(@PathVariable Long id) {
        return ResponseEntity.ok(driverService.getDriverById(id));
    }

    @PatchMapping("/{id}/approval")
    public ResponseEntity<DriverDto> updateApproval(@PathVariable Long id,
                                                    @Valid @RequestBody DriverDto.ApprovalRequest request) {
        return ResponseEntity.ok(driverService.updateApproval(id, request));
    }

    @PatchMapping("/{id}/availability")
    public ResponseEntity<DriverDto> updateAvailability(@PathVariable Long id,
                                                        @Valid @RequestBody DriverDto.AvailabilityRequest request) {
        return ResponseEntity.ok(driverService.updateAvailability(id, request.getOnline()));
    }

    @GetMapping("/{id}/earnings")
    public ResponseEntity<DriverDto.EarningsSummary> getEarnings(@PathVariable Long id) {
        return ResponseEntity.ok(driverService.getDriverEarnings(id));
    }

    @GetMapping("/{id}/ratings")
    public ResponseEntity<List<RatingDto>> getRatings(@PathVariable Long id) {
        return ResponseEntity.ok(driverService.getDriverRatings(id));
    }
}
