package com.kuet.rideease.service;

import com.kuet.rideease.dto.PaymentDto;
import com.kuet.rideease.dto.RatingDto;
import com.kuet.rideease.dto.RideDto;
import com.kuet.rideease.entity.*;
import com.kuet.rideease.exception.DuplicateResourceException;
import com.kuet.rideease.exception.InvalidRideStateException;
import com.kuet.rideease.exception.ResourceNotFoundException;
import com.kuet.rideease.exception.UnprocessableRequestException;
import com.kuet.rideease.pattern.*;
import com.kuet.rideease.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service("realRideService")
@RequiredArgsConstructor
public class RideServiceImpl implements RideService {

    private final RideRepository rideRepository;
    private final RideRejectionRepository rideRejectionRepository;
    private final PaymentRepository paymentRepository;
    private final RatingRepository ratingRepository;
    private final DriverProfileRepository driverProfileRepository;
    private final PlaceService placeService;
    private final DistanceService distanceService;
    private final FareCalculatorFactory fareCalculatorFactory;
    private final PaymentProcessorFactory paymentProcessorFactory;
    private final VehicleTypeFlyweightFactory vehicleTypeFlyweightFactory;
    private final InAppChannel inAppChannel;
    private final SmsLogChannel smsLogChannel;
    private final AuthHelperService authHelperService;

    @Override
    @Transactional
    @PreAuthorize("hasRole('PASSENGER')")
    public RideDto createRide(RideDto.CreateRequest request) {
        if (request.getPickupPlaceId().equals(request.getDropoffPlaceId())) {
            throw new UnprocessableRequestException("Pickup and drop-off cannot be the same place.");
        }
        User passenger = authHelperService.getCurrentUser();
        Place pickup = placeService.getPlaceEntityById(request.getPickupPlaceId());
        Place dropoff = placeService.getPlaceEntityById(request.getDropoffPlaceId());

        BigDecimal distanceKm = distanceService.calculateDistanceKm(
                pickup.getLatitude(), pickup.getLongitude(),
                dropoff.getLatitude(), dropoff.getLongitude()
        );
        PricingSettingsCache.Snapshot pricing = PricingSettingsCache.getInstance().getSnapshot();
        BigDecimal fare = fareCalculatorFactory.getCalculator(request.getVehicleType())
                .calculateFare(distanceKm, pricing);
        BigDecimal commission = pricing.calculateCommission(fare);
        BigDecimal driverEarning = fare.subtract(commission).setScale(2, RoundingMode.HALF_UP);

        Ride saved = rideRepository.save(Ride.builder()
                .passenger(passenger)
                .pickupPlace(pickup)
                .dropoffPlace(dropoff)
                .vehicleType(request.getVehicleType())
                .distanceKm(distanceKm)
                .fare(fare)
                .commissionAmount(commission)
                .driverEarning(driverEarning)
                .status(RideStatus.PENDING)
                .requestedAt(LocalDateTime.now())
                .build());

        return toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RideDto> getRidesForCurrentUser() {
        User current = authHelperService.getCurrentUser();
        List<Ride> rides;
        if (current.hasRole(RoleName.ROLE_ADMIN)) {
            rides = rideRepository.findAllByOrderByRequestedAtDesc();
        } else if (current.hasRole(RoleName.ROLE_DRIVER)) {
            rides = rideRepository.findByDriverIdOrderByRequestedAtDesc(current.getId());
        } else {
            rides = rideRepository.findByPassengerIdOrderByRequestedAtDesc(current.getId());
        }
        return rides.stream().map(this::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('DRIVER')")
    public List<RideDto> getIncomingRideRequestsForDriver() {
        User driver = authHelperService.getCurrentUser();
        requireApprovedDriver(driver);
        return rideRepository.findAvailablePendingRidesForDriver(driver.getId(), null)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('PASSENGER')")
    public Optional<RideDto> getCurrentActiveRideForPassenger() {
        User passenger = authHelperService.getCurrentUser();
        return rideRepository.findFirstByPassengerIdAndStatusInOrderByRequestedAtDesc(
                passenger.getId(),
                List.of(RideStatus.PENDING, RideStatus.ACCEPTED, RideStatus.IN_TRANSIT)
        ).map(this::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('DRIVER')")
    public Optional<RideDto> getCurrentActiveRideForDriver() {
        User driver = authHelperService.getCurrentUser();
        return rideRepository.findFirstByDriverIdAndStatusInOrderByRequestedAtDesc(
                driver.getId(),
                List.of(RideStatus.ACCEPTED, RideStatus.IN_TRANSIT)
        ).map(this::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public RideDto getRideById(Long rideId) {
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found."));
        return toDto(ride);
    }

    @Override
    @Transactional
    public RideDto updateRideStatus(Long rideId, RideDto.StatusUpdateRequest request) {
        User actor = authHelperService.getCurrentUser();
        Ride ride = rideRepository.findByIdForUpdate(rideId)
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found."));

        RideStatus target = request.getStatus();
        switch (target) {
            case ACCEPTED -> handleAccept(ride, actor);
            case IN_TRANSIT -> handleStartTrip(ride, actor);
            case COMPLETED -> handleCompleteTrip(ride, actor);
            case CANCELLED -> handleCancelTrip(ride, actor, request.getReason());
            default -> throw new InvalidRideStateException("This trip status change is not allowed.");
        }

        Ride saved = rideRepository.save(ride);
        dispatchNotifications(saved);
        return toDto(saved);
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('DRIVER')")
    public void rejectRide(Long rideId) {
        User driver = authHelperService.getCurrentUser();
        requireApprovedDriver(driver);
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found."));
        if (ride.getStatus() != RideStatus.PENDING) {
            throw new InvalidRideStateException("Only trips waiting for a driver can be declined.");
        }
        if (!rideRejectionRepository.existsByRideIdAndDriverId(rideId, driver.getId())) {
            rideRejectionRepository.save(RideRejection.builder()
                    .ride(ride)
                    .driver(driver)
                    .createdAt(LocalDateTime.now())
                    .build());
        }
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteRide(Long rideId) {
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found."));
        rideRepository.delete(ride);
    }

    @Override
    @Transactional
    @PreAuthorize("hasAnyRole('PASSENGER', 'ADMIN')")
    public PaymentDto createPayment(Long rideId, PaymentMethod method) {
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found."));
        if (ride.getStatus() != RideStatus.COMPLETED) {
            throw new InvalidRideStateException("Payment can only be made after the trip is completed.");
        }
        if (paymentRepository.existsByRideId(rideId)) {
            throw new DuplicateResourceException("This trip has already been paid.");
        }
        Payment payment = paymentProcessorFactory
                .getProcessor(method != null ? method : PaymentMethod.CASH)
                .processPayment(ride);
        Payment saved = paymentRepository.save(payment);
        return toPaymentDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentDto getPayment(Long rideId) {
        rideRepository.findById(rideId)
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found."));
        Payment payment = paymentRepository.findByRideId(rideId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment record not found for this trip."));
        return toPaymentDto(payment);
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('PASSENGER')")
    public RatingDto createRating(Long rideId, RatingDto.Request request) {
        User passenger = authHelperService.getCurrentUser();
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found."));
        if (ride.getStatus() != RideStatus.COMPLETED || ride.getDriver() == null) {
            throw new InvalidRideStateException("You can rate a driver only after the trip is completed.");
        }
        if (ratingRepository.existsByRideId(rideId)) {
            throw new DuplicateResourceException("You have already rated this trip.");
        }
        Rating saved = ratingRepository.save(Rating.builder()
                .ride(ride)
                .passenger(passenger)
                .driver(ride.getDriver())
                .stars(request.getStars())
                .comment(request.getComment() != null ? request.getComment().trim() : null)
                .createdAt(LocalDateTime.now())
                .build());
        return toRatingDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public RatingDto getRating(Long rideId) {
        rideRepository.findById(rideId)
                .orElseThrow(() -> new ResourceNotFoundException("Trip not found."));
        Rating rating = ratingRepository.findByRideId(rideId)
                .orElseThrow(() -> new ResourceNotFoundException("Rating not found for this trip."));
        return toRatingDto(rating);
    }

    private void handleAccept(Ride ride, User actor) {
        if (!actor.hasRole(RoleName.ROLE_DRIVER)) {
            throw new AccessDeniedException("Only drivers can accept a trip.");
        }
        requireApprovedDriver(actor);
        if (ride.getStatus() != RideStatus.PENDING) {
            throw new InvalidRideStateException("Another driver has already accepted this trip or it is no longer available.");
        }
        ride.setDriver(actor);
        ride.setStatus(RideStatus.ACCEPTED);
        ride.setAcceptedAt(LocalDateTime.now());
    }

    private void handleStartTrip(Ride ride, User actor) {
        if (ride.getStatus() != RideStatus.ACCEPTED) {
            throw new InvalidRideStateException("Trip can only be started after a driver has accepted it.");
        }
        requireAssignedDriverOrAdmin(ride, actor);
        ride.setStatus(RideStatus.IN_TRANSIT);
        ride.setStartedAt(LocalDateTime.now());
    }

    private void handleCompleteTrip(Ride ride, User actor) {
        if (ride.getStatus() != RideStatus.IN_TRANSIT) {
            throw new InvalidRideStateException("Trip can only be completed while on the way.");
        }
        requireAssignedDriverOrAdmin(ride, actor);
        ride.setStatus(RideStatus.COMPLETED);
        ride.setCompletedAt(LocalDateTime.now());
    }

    private void handleCancelTrip(Ride ride, User actor, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Please enter a reason for cancelling the trip.");
        }
        if (ride.getStatus() != RideStatus.PENDING && ride.getStatus() != RideStatus.ACCEPTED) {
            throw new InvalidRideStateException("Trips cannot be cancelled after pickup or completion.");
        }
        boolean isOwnerPassenger = ride.getPassenger().getId().equals(actor.getId());
        boolean isAssignedDriver = ride.getDriver() != null && ride.getDriver().getId().equals(actor.getId());
        boolean isAdmin = actor.hasRole(RoleName.ROLE_ADMIN);
        if (!isOwnerPassenger && !isAssignedDriver && !isAdmin) {
            throw new AccessDeniedException("You don't have access to cancel this trip.");
        }
        ride.setStatus(RideStatus.CANCELLED);
        ride.setCancelReason(reason.trim());
        ride.setCancelledAt(LocalDateTime.now());
    }

    private void requireApprovedDriver(User driverUser) {
        DriverProfile profile = driverProfileRepository.findByUserId(driverUser.getId())
                .orElseThrow(() -> new AccessDeniedException("Driver profile not found."));
        if (profile.getApprovalStatus() != ApprovalStatus.APPROVED) {
            throw new AccessDeniedException("Your application is being reviewed.");
        }
    }

    private void requireAssignedDriverOrAdmin(Ride ride, User actor) {
        boolean isAssignedDriver = ride.getDriver() != null && ride.getDriver().getId().equals(actor.getId());
        if (!isAssignedDriver && !actor.hasRole(RoleName.ROLE_ADMIN)) {
            throw new AccessDeniedException("Only the assigned driver can update this trip.");
        }
    }

    private void dispatchNotifications(Ride ride) {
        if (ride.getStatus() == RideStatus.ACCEPTED) {
            new RideAcceptedNotification(inAppChannel).notifyPassenger(ride);
            new RideAcceptedNotification(smsLogChannel).notifyPassenger(ride);
        } else if (ride.getStatus() == RideStatus.COMPLETED) {
            new RideCompletedNotification(inAppChannel).notifyPassenger(ride);
            new RideCompletedNotification(smsLogChannel).notifyPassenger(ride);
        } else if (ride.getStatus() == RideStatus.CANCELLED) {
            new RideCancelledNotification(inAppChannel).notifyPassenger(ride);
            new RideCancelledNotification(smsLogChannel).notifyPassenger(ride);
        }
    }

    private RideDto toDto(Ride ride) {
        String vehicleModel = null;
        String plateNumber = null;
        if (ride.getDriver() != null) {
            Optional<DriverProfile> dp = driverProfileRepository.findByUserId(ride.getDriver().getId());
            if (dp.isPresent() && dp.get().getPrimaryVehicle() != null) {
                vehicleModel = dp.get().getPrimaryVehicle().getModel();
                plateNumber = dp.get().getPrimaryVehicle().getPlateNumber();
            }
        }
        Optional<Rating> ratingOpt = ratingRepository.findByRideId(ride.getId());

        return RideDto.builder()
                .id(ride.getId())
                .passengerId(ride.getPassenger().getId())
                .passengerName(ride.getPassenger().getName())
                .passengerPhone(ride.getPassenger().getPhone())
                .driverId(ride.getDriver() != null ? ride.getDriver().getId() : null)
                .driverName(ride.getDriver() != null ? ride.getDriver().getName() : null)
                .driverPhone(ride.getDriver() != null ? ride.getDriver().getPhone() : null)
                .vehicleModel(vehicleModel)
                .plateNumber(plateNumber)
                .pickupPlaceId(ride.getPickupPlace().getId())
                .pickupPlaceName(ride.getPickupPlace().getName())
                .dropoffPlaceId(ride.getDropoffPlace().getId())
                .dropoffPlaceName(ride.getDropoffPlace().getName())
                .vehicleType(ride.getVehicleType())
                .vehicleLabel(vehicleTypeFlyweightFactory.getVehicleTypeInfo(ride.getVehicleType()).label())
                .distanceKm(ride.getDistanceKm())
                .fare(ride.getFare())
                .commissionAmount(ride.getCommissionAmount())
                .driverEarning(ride.getDriverEarning())
                .status(ride.getStatus())
                .statusText(ride.getStatus().getFriendlyText())
                .cancelReason(ride.getCancelReason())
                .paid(paymentRepository.existsByRideId(ride.getId()))
                .rated(ratingOpt.isPresent())
                .ratingStars(ratingOpt.map(Rating::getStars).orElse(null))
                .ratingComment(ratingOpt.map(Rating::getComment).orElse(null))
                .requestedAt(ride.getRequestedAt())
                .acceptedAt(ride.getAcceptedAt())
                .startedAt(ride.getStartedAt())
                .completedAt(ride.getCompletedAt())
                .cancelledAt(ride.getCancelledAt())
                .build();
    }

    private PaymentDto toPaymentDto(Payment payment) {
        return PaymentDto.builder()
                .id(payment.getId())
                .rideId(payment.getRide().getId())
                .method(payment.getMethod())
                .amount(payment.getAmount())
                .status(payment.getStatus())
                .paidAt(payment.getPaidAt())
                .build();
    }

    private RatingDto toRatingDto(Rating rating) {
        return RatingDto.builder()
                .id(rating.getId())
                .rideId(rating.getRide().getId())
                .passengerId(rating.getPassenger().getId())
                .passengerName(rating.getPassenger().getName())
                .driverId(rating.getDriver().getId())
                .stars(rating.getStars())
                .comment(rating.getComment())
                .createdAt(rating.getCreatedAt())
                .build();
    }
}
