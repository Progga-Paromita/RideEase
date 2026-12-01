package com.kuet.rideease.controller;

import com.kuet.rideease.dto.FareEstimateDto;
import com.kuet.rideease.dto.PlaceDto;
import com.kuet.rideease.entity.RoleName;
import com.kuet.rideease.entity.User;
import com.kuet.rideease.service.AuthHelperService;
import com.kuet.rideease.service.PlaceService;
import com.kuet.rideease.service.PricingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PlaceRestController {

    private final PlaceService placeService;
    private final PricingService pricingService;
    private final AuthHelperService authHelperService;

    @GetMapping("/places")
    public ResponseEntity<List<PlaceDto>> getPlaces() {
        User current = authHelperService.getCurrentUser();
        if (current.hasRole(RoleName.ROLE_ADMIN)) {
            return ResponseEntity.ok(placeService.getAllPlaces());
        }
        return ResponseEntity.ok(placeService.getActivePlaces());
    }

    @GetMapping("/places/{id}")
    public ResponseEntity<PlaceDto> getPlaceById(@PathVariable Long id) {
        return ResponseEntity.ok(placeService.getPlaceById(id));
    }

    @PostMapping("/places")
    public ResponseEntity<PlaceDto> createPlace(@Valid @RequestBody PlaceDto.Request request) {
        PlaceDto created = placeService.createPlace(request);
        return ResponseEntity
                .created(URI.create("/api/places/" + created.getId()))
                .body(created);
    }

    @PutMapping("/places/{id}")
    public ResponseEntity<PlaceDto> updatePlace(@PathVariable Long id,
                                                @Valid @RequestBody PlaceDto.Request request) {
        return ResponseEntity.ok(placeService.updatePlace(id, request));
    }

    @DeleteMapping("/places/{id}")
    public ResponseEntity<Void> deletePlace(@PathVariable Long id) {
        placeService.deletePlace(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/fare-estimates")
    public ResponseEntity<FareEstimateDto> estimateFare(@Valid @RequestBody FareEstimateDto.Request request) {
        return ResponseEntity.ok(pricingService.estimateFare(request));
    }
}
