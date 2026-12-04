package com.kuet.rideease.service;

import com.kuet.rideease.dto.PaymentDto;
import com.kuet.rideease.dto.RatingDto;
import com.kuet.rideease.dto.RideDto;
import com.kuet.rideease.entity.PaymentMethod;

import java.util.List;
import java.util.Optional;

public interface RideService {
    RideDto createRide(RideDto.CreateRequest request);

    List<RideDto> getRidesForCurrentUser();

    List<RideDto> getIncomingRideRequestsForDriver();

    Optional<RideDto> getCurrentActiveRideForPassenger();

    Optional<RideDto> getCurrentActiveRideForDriver();

    RideDto getRideById(Long rideId);

    RideDto updateRideStatus(Long rideId, RideDto.StatusUpdateRequest request);

    void rejectRide(Long rideId);

    void deleteRide(Long rideId);

    PaymentDto createPayment(Long rideId, PaymentMethod method);

    PaymentDto getPayment(Long rideId);

    RatingDto createRating(Long rideId, RatingDto.Request request);

    RatingDto getRating(Long rideId);
}
