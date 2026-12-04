package com.kuet.rideease.service;

import com.kuet.rideease.dto.PlaceDto;
import com.kuet.rideease.entity.Place;
import com.kuet.rideease.exception.DuplicateResourceException;
import com.kuet.rideease.exception.InvalidRideStateException;
import com.kuet.rideease.exception.ResourceNotFoundException;
import com.kuet.rideease.repository.PlaceRepository;
import com.kuet.rideease.repository.RideRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service("realPlaceService")
@RequiredArgsConstructor
public class PlaceServiceImpl implements PlaceService {

    private final PlaceRepository placeRepository;
    private final RideRepository rideRepository;

    @Override
    @Transactional(readOnly = true)
    public List<PlaceDto> getActivePlaces() {
        return placeRepository.findByActiveTrueOrderByNameAsc()
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlaceDto> getAllPlaces() {
        return placeRepository.findAllByOrderByNameAsc()
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PlaceDto getPlaceById(Long id) {
        return toDto(getPlaceEntityById(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Place getPlaceEntityById(Long id) {
        return placeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Place not found."));
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public PlaceDto createPlace(PlaceDto.Request request) {
        String trimmedName = request.getName().trim();
        if (placeRepository.existsByNameIgnoreCase(trimmedName)) {
            throw new DuplicateResourceException("A place with this name already exists.");
        }
        Place place = Place.builder()
                .name(trimmedName)
                .area(request.getArea() != null ? request.getArea().trim() : null)
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .active(request.getActive() == null || request.getActive())
                .build();
        return toDto(placeRepository.save(place));
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public PlaceDto updatePlace(Long id, PlaceDto.Request request) {
        Place place = getPlaceEntityById(id);
        String trimmedName = request.getName().trim();
        if (placeRepository.existsByNameIgnoreCaseAndIdNot(trimmedName, id)) {
            throw new DuplicateResourceException("Another place with this name already exists.");
        }
        place.setName(trimmedName);
        place.setArea(request.getArea() != null ? request.getArea().trim() : null);
        place.setLatitude(request.getLatitude());
        place.setLongitude(request.getLongitude());
        if (request.getActive() != null) {
            place.setActive(request.getActive());
        }
        return toDto(placeRepository.save(place));
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void deletePlace(Long id) {
        Place place = getPlaceEntityById(id);
        if (rideRepository.existsByPickupPlaceIdOrDropoffPlaceId(id, id)) {
            throw new InvalidRideStateException("This place has already been used in past trips and cannot be removed.");
        }
        placeRepository.delete(place);
    }

    private PlaceDto toDto(Place place) {
        return PlaceDto.builder()
                .id(place.getId())
                .name(place.getName())
                .area(place.getArea())
                .latitude(place.getLatitude())
                .longitude(place.getLongitude())
                .active(place.isActive())
                .build();
    }
}
