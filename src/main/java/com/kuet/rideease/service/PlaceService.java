package com.kuet.rideease.service;

import com.kuet.rideease.dto.PlaceDto;
import com.kuet.rideease.entity.Place;

import java.util.List;

public interface PlaceService {
    List<PlaceDto> getActivePlaces();

    List<PlaceDto> getAllPlaces();

    PlaceDto getPlaceById(Long id);

    Place getPlaceEntityById(Long id);

    PlaceDto createPlace(PlaceDto.Request request);

    PlaceDto updatePlace(Long id, PlaceDto.Request request);

    void deletePlace(Long id);
}
