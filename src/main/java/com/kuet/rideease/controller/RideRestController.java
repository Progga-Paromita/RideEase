package com.kuet.rideease.controller;

import com.kuet.rideease.dto.PaymentDto;
import com.kuet.rideease.dto.RatingDto;
import com.kuet.rideease.dto.RideDto;
import com.kuet.rideease.entity.PaymentMethod;
import com.kuet.rideease.service.RideService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rides")
@RequiredArgsConstructor
public class RideRestController {

    private final RideService rideService;

    @GetMapping
    public ResponseEntity<List<RideDto>> getRides() {
        return ResponseEntity.ok(rideService.getRidesForCurrentUser());
    }

    @PostMapping
    public ResponseEntity<RideDto> createRide(@Valid @RequestBody RideDto.CreateRequest request) {
        RideDto created = rideService.createRide(request);
        return ResponseEntity
                .created(URI.create("/api/rides/" + created.getId()))
                .body(created);
    }

    @GetMapping("/{id}")
    public ResponseEntity<RideDto> getRideById(@PathVariable Long id) {
        return ResponseEntity.ok(rideService.getRideById(id));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<RideDto> updateRideStatus(@PathVariable Long id,
                                                    @Valid @RequestBody RideDto.StatusUpdateRequest request) {
        return ResponseEntity.ok(rideService.updateRideStatus(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRide(@PathVariable Long id) {
        rideService.deleteRide(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/rejections")
    public ResponseEntity<Map<String, String>> rejectRide(@PathVariable Long id) {
        rideService.rejectRide(id);
        return ResponseEntity
                .created(URI.create("/api/rides/" + id + "/rejections"))
                .body(Map.of("message", "Trip request declined."));
    }

    @PostMapping("/{id}/payment")
    public ResponseEntity<PaymentDto> createPayment(@PathVariable Long id,
                                                    @RequestBody(required = false) PaymentDto.Request request) {
        PaymentMethod method = request != null && request.getMethod() != null
                ? request.getMethod()
                : PaymentMethod.CASH;
        PaymentDto created = rideService.createPayment(id, method);
        return ResponseEntity
                .created(URI.create("/api/rides/" + id + "/payment"))
                .body(created);
    }

    @GetMapping("/{id}/payment")
    public ResponseEntity<PaymentDto> getPayment(@PathVariable Long id) {
        return ResponseEntity.ok(rideService.getPayment(id));
    }

    @PostMapping("/{id}/rating")
    public ResponseEntity<RatingDto> createRating(@PathVariable Long id,
                                                  @Valid @RequestBody RatingDto.Request request) {
        RatingDto created = rideService.createRating(id, request);
        return ResponseEntity
                .created(URI.create("/api/rides/" + id + "/rating"))
                .body(created);
    }

    @GetMapping("/{id}/rating")
    public ResponseEntity<RatingDto> getRating(@PathVariable Long id) {
        return ResponseEntity.ok(rideService.getRating(id));
    }
}
