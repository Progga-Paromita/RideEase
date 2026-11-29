package com.kuet.rideease.service;

import com.kuet.rideease.dto.DriverDto;
import com.kuet.rideease.dto.PricingSettingsDto;
import com.kuet.rideease.entity.*;
import com.kuet.rideease.pattern.*;
import com.kuet.rideease.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DriverAndPricingServiceUnitTest {

    @Mock
    private DriverProfileRepository driverProfileRepository;
    @Mock
    private VehicleRepository vehicleRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private RideRepository rideRepository;
    @Mock
    private RatingRepository ratingRepository;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private PricingSettingsRepository pricingSettingsRepository;
    @Mock
    private PlaceService placeService;
    @Mock
    private AuthHelperService authHelperService;

    private DriverService driverService;
    private PricingService pricingService;

    @BeforeEach
    void setUp() {
        driverService = new DriverService(
                driverProfileRepository,
                vehicleRepository,
                userRepository,
                roleRepository,
                rideRepository,
                ratingRepository,
                paymentRepository,
                new VehicleTypeFlyweightFactory(),
                authHelperService,
                new BCryptPasswordEncoder()
        );

        pricingService = new PricingService(
                pricingSettingsRepository,
                placeService,
                new DistanceServiceAdapter(new LegacyGeoCalculator()),
                new FareCalculatorFactory(),
                new VehicleTypeFlyweightFactory()
        );
    }

    @Test
    void driverEarningsTotalsCalculateGrossCommissionAndKeptAccurately() {
        User driverUser = User.builder()
                .id(10L).name("Kamrul").email("driver@rideease.com").phone("01711000003")
                .roles(Set.of(Role.builder().name(RoleName.ROLE_DRIVER).build()))
                .build();
        User passenger = User.builder().id(20L).name("Tanvir").build();
        DriverProfile profile = DriverProfile.builder()
                .id(5L).user(driverUser).licenseNumber("DL-1").nationalId("NID-1")
                .approvalStatus(ApprovalStatus.APPROVED)
                .build();

        Place p1 = Place.builder().id(1L).name("KUET").build();
        Place p2 = Place.builder().id(2L).name("Dakbangla").build();

        Ride r1 = Ride.builder()
                .id(1L).passenger(passenger).driver(driverUser).pickupPlace(p1).dropoffPlace(p2)
                .vehicleType(VehicleType.CAR).distanceKm(new BigDecimal("10.00"))
                .fare(new BigDecimal("200.00")).commissionAmount(new BigDecimal("30.00"))
                .driverEarning(new BigDecimal("170.00")).status(RideStatus.COMPLETED)
                .build();
        Ride r2 = Ride.builder()
                .id(2L).passenger(passenger).driver(driverUser).pickupPlace(p2).dropoffPlace(p1)
                .vehicleType(VehicleType.CAR).distanceKm(new BigDecimal("4.00"))
                .fare(new BigDecimal("100.00")).commissionAmount(new BigDecimal("15.00"))
                .driverEarning(new BigDecimal("85.00")).status(RideStatus.COMPLETED)
                .build();

        when(driverProfileRepository.findById(5L)).thenReturn(Optional.of(profile));
        when(authHelperService.getCurrentUser()).thenReturn(driverUser);
        when(rideRepository.findByDriverIdAndStatusOrderByCompletedAtDesc(10L, RideStatus.COMPLETED))
                .thenReturn(List.of(r1, r2));
        when(ratingRepository.getAverageStarsByDriverId(10L)).thenReturn(4.666);
        when(ratingRepository.findByDriverIdOrderByCreatedAtDesc(10L)).thenReturn(List.of());

        DriverDto.EarningsSummary summary = driverService.getDriverEarnings(5L);

        assertThat(summary.getCompletedTripsCount()).isEqualTo(2);
        assertThat(summary.getTotalGrossFare()).isEqualByComparingTo("300.00");
        assertThat(summary.getTotalPlatformCommission()).isEqualByComparingTo("45.00");
        assertThat(summary.getTotalAmountKept()).isEqualByComparingTo("255.00");
        assertThat(summary.getAverageRating()).isEqualTo(4.7);
    }

    @Test
    void rejectingDriverApplicationRequiresReason() {
        User driverUser = User.builder().id(10L).name("Applicant").build();
        DriverProfile profile = DriverProfile.builder()
                .id(7L).user(driverUser).approvalStatus(ApprovalStatus.PENDING).build();
        when(driverProfileRepository.findById(7L)).thenReturn(Optional.of(profile));

        assertThatThrownBy(() -> driverService.updateApproval(7L,
                DriverDto.ApprovalRequest.builder().status(ApprovalStatus.REJECTED).reason("").build()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void updatingPricingSettingsRefreshesSingletonCacheImmediately() {
        PricingSettings entity = PricingSettings.builder()
                .id(1L)
                .baseFare(new BigDecimal("30.00"))
                .bikePerKm(new BigDecimal("12.00"))
                .carPerKm(new BigDecimal("25.00"))
                .commissionPercent(new BigDecimal("15.00"))
                .build();

        when(pricingSettingsRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(entity));
        when(pricingSettingsRepository.save(any(PricingSettings.class))).thenAnswer(inv -> inv.getArgument(0));

        pricingService.updatePricingSettings(PricingSettingsDto.Request.builder()
                .baseFare(new BigDecimal("50.00"))
                .bikePerKm(new BigDecimal("14.00"))
                .carPerKm(new BigDecimal("28.00"))
                .commissionPercent(new BigDecimal("18.00"))
                .build());

        PricingSettingsCache.Snapshot snap = PricingSettingsCache.getInstance().getSnapshot();
        assertThat(snap.baseFare()).isEqualByComparingTo("50.00");
        assertThat(snap.bikePerKm()).isEqualByComparingTo("14.00");
        assertThat(snap.carPerKm()).isEqualByComparingTo("28.00");
        assertThat(snap.commissionPercent()).isEqualByComparingTo("18.00");
    }
}
