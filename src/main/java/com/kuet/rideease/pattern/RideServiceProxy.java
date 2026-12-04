package com.kuet.rideease.pattern;

import com.kuet.rideease.dto.PaymentDto;
import com.kuet.rideease.dto.RatingDto;
import com.kuet.rideease.dto.RideDto;
import com.kuet.rideease.entity.PaymentMethod;
import com.kuet.rideease.entity.RideStatus;
import com.kuet.rideease.entity.RoleName;
import com.kuet.rideease.entity.User;
import com.kuet.rideease.service.AuthHelperService;
import com.kuet.rideease.service.RideService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

// PATTERN: Proxy - Wraps RideServiceImpl to enforce ride ownership checks and record audit log entries before delegating ride operations.
@Slf4j
@Primary
@Service
public class RideServiceProxy implements RideService {

    private final RideService delegate;
    private final AuthHelperService authHelperService;

    public RideServiceProxy(@Qualifier("realRideService") RideService delegate,
                            AuthHelperService authHelperService) {
        this.delegate = delegate;
        this.authHelperService = authHelperService;
    }

    @Override
    public RideDto createRide(RideDto.CreateRequest request) {
        User current = authHelperService.getCurrentUser();
        log.info("[AUDIT] User {} requesting new {} ride ({} -> {})",
                current.getEmail(), request.getVehicleType(), request.getPickupPlaceId(), request.getDropoffPlaceId());
        return delegate.createRide(request);
    }

    @Override
    public List<RideDto> getRidesForCurrentUser() {
        User current = authHelperService.getCurrentUser();
        log.info("[AUDIT] User {} listing trips", current.getEmail());
        return delegate.getRidesForCurrentUser();
    }

    @Override
    public List<RideDto> getIncomingRideRequestsForDriver() {
        User current = authHelperService.getCurrentUser();
        log.info("[AUDIT] Driver {} viewing incoming ride requests", current.getEmail());
        return delegate.getIncomingRideRequestsForDriver();
    }

    @Override
    public Optional<RideDto> getCurrentActiveRideForPassenger() {
        return delegate.getCurrentActiveRideForPassenger();
    }

    @Override
    public Optional<RideDto> getCurrentActiveRideForDriver() {
        return delegate.getCurrentActiveRideForDriver();
    }

    @Override
    public RideDto getRideById(Long rideId) {
        User current = authHelperService.getCurrentUser();
        RideDto ride = delegate.getRideById(rideId);
        verifyCanAccessRide(ride, current, true);
        log.info("[AUDIT] User {} accessed ride #{}", current.getEmail(), rideId);
        return ride;
    }

    @Override
    public RideDto updateRideStatus(Long rideId, RideDto.StatusUpdateRequest request) {
        User current = authHelperService.getCurrentUser();
        log.info("[AUDIT] User {} updating ride #{} status to {}", current.getEmail(), rideId, request.getStatus());
        return delegate.updateRideStatus(rideId, request);
    }

    @Override
    public void rejectRide(Long rideId) {
        User current = authHelperService.getCurrentUser();
        log.info("[AUDIT] Driver {} declining ride #{}", current.getEmail(), rideId);
        delegate.rejectRide(rideId);
    }

    @Override
    public void deleteRide(Long rideId) {
        User current = authHelperService.getCurrentUser();
        log.info("[AUDIT] Admin {} deleting ride #{}", current.getEmail(), rideId);
        delegate.deleteRide(rideId);
    }

    @Override
    public PaymentDto createPayment(Long rideId, PaymentMethod method) {
        User current = authHelperService.getCurrentUser();
        RideDto ride = delegate.getRideById(rideId);
        verifyPassengerOwnerOrAdmin(ride, current);
        log.info("[AUDIT] User {} paying for ride #{}", current.getEmail(), rideId);
        return delegate.createPayment(rideId, method);
    }

    @Override
    public PaymentDto getPayment(Long rideId) {
        User current = authHelperService.getCurrentUser();
        RideDto ride = delegate.getRideById(rideId);
        verifyCanAccessRide(ride, current, false);
        return delegate.getPayment(rideId);
    }

    @Override
    public RatingDto createRating(Long rideId, RatingDto.Request request) {
        User current = authHelperService.getCurrentUser();
        RideDto ride = delegate.getRideById(rideId);
        verifyPassengerOwnerOrAdmin(ride, current);
        log.info("[AUDIT] Passenger {} rating ride #{} ({} stars)", current.getEmail(), rideId, request.getStars());
        return delegate.createRating(rideId, request);
    }

    @Override
    public RatingDto getRating(Long rideId) {
        User current = authHelperService.getCurrentUser();
        RideDto ride = delegate.getRideById(rideId);
        verifyCanAccessRide(ride, current, false);
        return delegate.getRating(rideId);
    }

    private void verifyPassengerOwnerOrAdmin(RideDto ride, User current) {
        if (!current.hasRole(RoleName.ROLE_ADMIN) && !ride.getPassengerId().equals(current.getId())) {
            throw new AccessDeniedException("You don't have access to this trip.");
        }
    }

    private void verifyCanAccessRide(RideDto ride, User current, boolean allowDriverViewPending) {
        if (current.hasRole(RoleName.ROLE_ADMIN)) {
            return;
        }
        if (ride.getPassengerId().equals(current.getId())) {
            return;
        }
        if (ride.getDriverId() != null && ride.getDriverId().equals(current.getId())) {
            return;
        }
        if (allowDriverViewPending && current.hasRole(RoleName.ROLE_DRIVER) && ride.getStatus() == RideStatus.PENDING) {
            return;
        }
        throw new AccessDeniedException("You don't have access to this trip.");
    }
}
