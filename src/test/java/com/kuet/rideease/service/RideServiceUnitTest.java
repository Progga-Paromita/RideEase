package com.kuet.rideease.service;

import com.kuet.rideease.dto.PaymentDto;
import com.kuet.rideease.dto.RatingDto;
import com.kuet.rideease.dto.RideDto;
import com.kuet.rideease.entity.*;
import com.kuet.rideease.exception.DuplicateResourceException;
import com.kuet.rideease.exception.InvalidRideStateException;
import com.kuet.rideease.exception.UnprocessableRequestException;
import com.kuet.rideease.pattern.*;
import com.kuet.rideease.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RideServiceUnitTest {

    @Mock
    private RideRepository rideRepository;
    @Mock
    private RideRejectionRepository rideRejectionRepository;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private RatingRepository ratingRepository;
    @Mock
    private DriverProfileRepository driverProfileRepository;
    @Mock
    private PlaceService placeService;
    @Mock
    private InAppChannel inAppChannel;
    @Mock
    private SmsLogChannel smsLogChannel;
    @Mock
    private AuthHelperService authHelperService;

    private RideServiceImpl rideService;
    private User passenger;
    private User driverOne;
    private User driverTwo;
    private Place kuet;
    private Place shibbari;

    @BeforeEach
    void setUp() {
        PricingSettingsCache.getInstance().refresh(
                new BigDecimal("30.00"),
                new BigDecimal("12.00"),
                new BigDecimal("25.00"),
                new BigDecimal("15.00")
        );

        DistanceService distanceService = new DistanceServiceAdapter(new LegacyGeoCalculator());
        rideService = new RideServiceImpl(
                rideRepository,
                rideRejectionRepository,
                paymentRepository,
                ratingRepository,
                driverProfileRepository,
                placeService,
                distanceService,
                new FareCalculatorFactory(),
                new PaymentProcessorFactory(),
                new VehicleTypeFlyweightFactory(),
                inAppChannel,
                smsLogChannel,
                authHelperService
        );

        passenger = User.builder()
                .id(1L).name("Tanvir").email("passenger@rideease.com").phone("01711000002")
                .roles(Set.of(Role.builder().name(RoleName.ROLE_PASSENGER).build()))
                .build();
        driverOne = User.builder()
                .id(2L).name("Kamrul").email("driver1@rideease.com").phone("01711000003")
                .roles(Set.of(Role.builder().name(RoleName.ROLE_DRIVER).build()))
                .build();
        driverTwo = User.builder()
                .id(3L).name("Rashed").email("driver2@rideease.com").phone("01711000004")
                .roles(Set.of(Role.builder().name(RoleName.ROLE_DRIVER).build()))
                .build();

        kuet = Place.builder().id(1L).name("KUET Main Gate").latitude(22.9005).longitude(89.5024).active(true).build();
        shibbari = Place.builder().id(2L).name("Shibbari More").latitude(22.8203).longitude(89.5533).active(true).build();
    }

    @Test
    void createRideCalculatesFareCommissionAndDriverEarning() {
        when(authHelperService.getCurrentUser()).thenReturn(passenger);
        when(placeService.getPlaceEntityById(1L)).thenReturn(kuet);
        when(placeService.getPlaceEntityById(2L)).thenReturn(shibbari);
        when(rideRepository.save(any(Ride.class))).thenAnswer(inv -> {
            Ride r = inv.getArgument(0);
            r.setId(100L);
            return r;
        });

        RideDto created = rideService.createRide(RideDto.CreateRequest.builder()
                .pickupPlaceId(1L)
                .dropoffPlaceId(2L)
                .vehicleType(VehicleType.CAR)
                .build());

        assertThat(created.getStatus()).isEqualTo(RideStatus.PENDING);
        assertThat(created.getDistanceKm()).isGreaterThan(new BigDecimal("9.50"));
        assertThat(created.getFare()).isEqualByComparingTo(created.getCommissionAmount().add(created.getDriverEarning()));
    }

    @Test
    void createRideRejectsIdenticalPickupAndDropoff() {
        assertThatThrownBy(() -> rideService.createRide(RideDto.CreateRequest.builder()
                .pickupPlaceId(1L)
                .dropoffPlaceId(1L)
                .vehicleType(VehicleType.BIKE)
                .build()))
                .isInstanceOf(UnprocessableRequestException.class);
    }

    @Test
    void validRideLifecycleFromPendingToCompletedSucceeds() {
        Ride ride = Ride.builder()
                .id(10L).passenger(passenger).pickupPlace(kuet).dropoffPlace(shibbari)
                .vehicleType(VehicleType.CAR).distanceKm(new BigDecimal("10.00"))
                .fare(new BigDecimal("280.00")).commissionAmount(new BigDecimal("42.00"))
                .driverEarning(new BigDecimal("238.00")).status(RideStatus.PENDING)
                .build();

        DriverProfile approvedProfile = DriverProfile.builder()
                .id(1L).user(driverOne).approvalStatus(ApprovalStatus.APPROVED).build();

        when(authHelperService.getCurrentUser()).thenReturn(driverOne);
        when(driverProfileRepository.findByUserId(2L)).thenReturn(Optional.of(approvedProfile));
        when(rideRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(ride));
        when(rideRepository.save(any(Ride.class))).thenAnswer(inv -> inv.getArgument(0));

        RideDto accepted = rideService.updateRideStatus(10L,
                RideDto.StatusUpdateRequest.builder().status(RideStatus.ACCEPTED).build());
        assertThat(accepted.getStatus()).isEqualTo(RideStatus.ACCEPTED);

        RideDto started = rideService.updateRideStatus(10L,
                RideDto.StatusUpdateRequest.builder().status(RideStatus.IN_TRANSIT).build());
        assertThat(started.getStatus()).isEqualTo(RideStatus.IN_TRANSIT);

        RideDto completed = rideService.updateRideStatus(10L,
                RideDto.StatusUpdateRequest.builder().status(RideStatus.COMPLETED).build());
        assertThat(completed.getStatus()).isEqualTo(RideStatus.COMPLETED);
    }

    @Test
    void invalidTransitionFromPendingDirectlyToCompletedThrowsConflict() {
        Ride ride = Ride.builder()
                .id(11L).passenger(passenger).driver(driverOne).pickupPlace(kuet).dropoffPlace(shibbari)
                .vehicleType(VehicleType.BIKE).distanceKm(new BigDecimal("5.00"))
                .fare(new BigDecimal("90.00")).commissionAmount(new BigDecimal("13.50"))
                .driverEarning(new BigDecimal("76.50")).status(RideStatus.PENDING)
                .build();

        when(authHelperService.getCurrentUser()).thenReturn(driverOne);
        when(rideRepository.findByIdForUpdate(11L)).thenReturn(Optional.of(ride));

        assertThatThrownBy(() -> rideService.updateRideStatus(11L,
                RideDto.StatusUpdateRequest.builder().status(RideStatus.COMPLETED).build()))
                .isInstanceOf(InvalidRideStateException.class);
    }

    @Test
    void cancelRideRequiresNonBlankReason() {
        Ride ride = Ride.builder()
                .id(12L).passenger(passenger).pickupPlace(kuet).dropoffPlace(shibbari)
                .vehicleType(VehicleType.BIKE).status(RideStatus.PENDING)
                .fare(new BigDecimal("90.00")).commissionAmount(new BigDecimal("13.50"))
                .driverEarning(new BigDecimal("76.50")).distanceKm(new BigDecimal("5.00"))
                .build();

        when(authHelperService.getCurrentUser()).thenReturn(passenger);
        when(rideRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(ride));

        assertThatThrownBy(() -> rideService.updateRideStatus(12L,
                RideDto.StatusUpdateRequest.builder().status(RideStatus.CANCELLED).reason("   ").build()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void cancelRideBeforePickupWithReasonSucceedsAndBlocksCancelOnceInTransit() {
        Ride ride = Ride.builder()
                .id(13L).passenger(passenger).pickupPlace(kuet).dropoffPlace(shibbari)
                .vehicleType(VehicleType.BIKE).status(RideStatus.ACCEPTED).driver(driverOne)
                .fare(new BigDecimal("90.00")).commissionAmount(new BigDecimal("13.50"))
                .driverEarning(new BigDecimal("76.50")).distanceKm(new BigDecimal("5.00"))
                .build();

        when(authHelperService.getCurrentUser()).thenReturn(passenger);
        when(rideRepository.findByIdForUpdate(13L)).thenReturn(Optional.of(ride));
        when(rideRepository.save(any(Ride.class))).thenAnswer(inv -> inv.getArgument(0));

        RideDto cancelled = rideService.updateRideStatus(13L,
                RideDto.StatusUpdateRequest.builder().status(RideStatus.CANCELLED).reason("Delayed meeting").build());
        assertThat(cancelled.getStatus()).isEqualTo(RideStatus.CANCELLED);
        assertThat(cancelled.getCancelReason()).isEqualTo("Delayed meeting");

        ride.setStatus(RideStatus.IN_TRANSIT);
        assertThatThrownBy(() -> rideService.updateRideStatus(13L,
                RideDto.StatusUpdateRequest.builder().status(RideStatus.CANCELLED).reason("Too late").build()))
                .isInstanceOf(InvalidRideStateException.class);
    }

    @Test
    void driverAcceptRaceGuardPreventsSecondDriverFromAcceptingSameRide() {
        Ride ride = Ride.builder()
                .id(14L).passenger(passenger).pickupPlace(kuet).dropoffPlace(shibbari)
                .vehicleType(VehicleType.CAR).status(RideStatus.PENDING)
                .fare(new BigDecimal("200.00")).commissionAmount(new BigDecimal("30.00"))
                .driverEarning(new BigDecimal("170.00")).distanceKm(new BigDecimal("6.80"))
                .build();

        when(driverProfileRepository.findByUserId(2L)).thenReturn(Optional.of(
                DriverProfile.builder().id(1L).user(driverOne).approvalStatus(ApprovalStatus.APPROVED).build()));
        when(driverProfileRepository.findByUserId(3L)).thenReturn(Optional.of(
                DriverProfile.builder().id(2L).user(driverTwo).approvalStatus(ApprovalStatus.APPROVED).build()));
        when(rideRepository.findByIdForUpdate(14L)).thenReturn(Optional.of(ride));
        when(rideRepository.save(any(Ride.class))).thenAnswer(inv -> inv.getArgument(0));

        // First driver accepts
        when(authHelperService.getCurrentUser()).thenReturn(driverOne);
        rideService.updateRideStatus(14L, RideDto.StatusUpdateRequest.builder().status(RideStatus.ACCEPTED).build());

        // Second driver tries to accept the same ride
        when(authHelperService.getCurrentUser()).thenReturn(driverTwo);
        assertThatThrownBy(() -> rideService.updateRideStatus(14L,
                RideDto.StatusUpdateRequest.builder().status(RideStatus.ACCEPTED).build()))
                .isInstanceOf(InvalidRideStateException.class);
    }

    @Test
    void paymentAndRatingEnforceCompletedStatusAndRejectDuplicates() {
        Ride completedRide = Ride.builder()
                .id(15L).passenger(passenger).driver(driverOne).pickupPlace(kuet).dropoffPlace(shibbari)
                .vehicleType(VehicleType.CAR).status(RideStatus.COMPLETED)
                .fare(new BigDecimal("200.00")).commissionAmount(new BigDecimal("30.00"))
                .driverEarning(new BigDecimal("170.00")).distanceKm(new BigDecimal("6.80"))
                .build();

        when(rideRepository.findById(15L)).thenReturn(Optional.of(completedRide));
        when(paymentRepository.existsByRideId(15L)).thenReturn(false).thenReturn(true);
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> {
            Payment p = inv.getArgument(0);
            p.setId(50L);
            return p;
        });

        PaymentDto paid = rideService.createPayment(15L, PaymentMethod.CASH);
        assertThat(paid.getAmount()).isEqualByComparingTo("200.00");

        assertThatThrownBy(() -> rideService.createPayment(15L, PaymentMethod.CASH))
                .isInstanceOf(DuplicateResourceException.class);

        when(authHelperService.getCurrentUser()).thenReturn(passenger);
        when(ratingRepository.existsByRideId(15L)).thenReturn(false).thenReturn(true);
        when(ratingRepository.save(any(Rating.class))).thenAnswer(inv -> {
            Rating r = inv.getArgument(0);
            r.setId(60L);
            return r;
        });

        RatingDto rating = rideService.createRating(15L, RatingDto.Request.builder().stars(5).comment("Smooth drive").build());
        assertThat(rating.getStars()).isEqualTo(5);

        assertThatThrownBy(() -> rideService.createRating(15L, RatingDto.Request.builder().stars(4).build()))
                .isInstanceOf(DuplicateResourceException.class);
    }
}
