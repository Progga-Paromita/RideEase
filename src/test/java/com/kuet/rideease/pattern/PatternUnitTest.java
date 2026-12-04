package com.kuet.rideease.pattern;

import com.kuet.rideease.dto.PlaceDto;
import com.kuet.rideease.dto.RideDto;
import com.kuet.rideease.entity.*;
import com.kuet.rideease.repository.NotificationRepository;
import com.kuet.rideease.service.AuthHelperService;
import com.kuet.rideease.service.PlaceService;
import com.kuet.rideease.service.RideService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PatternUnitTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private ExternalSmsClient externalSmsClient;

    @Mock
    private PlaceService realPlaceService;

    @Mock
    private RideService realRideService;

    @Mock
    private AuthHelperService authHelperService;

    @BeforeEach
    void resetSingleton() {
        PricingSettingsCache.getInstance().refresh(
                new BigDecimal("30.00"),
                new BigDecimal("12.00"),
                new BigDecimal("25.00"),
                new BigDecimal("15.00")
        );
    }

    @Test
    void pricingSettingsSingletonMaintainsSingleInstanceAndCalculatesCommission() {
        PricingSettingsCache first = PricingSettingsCache.getInstance();
        PricingSettingsCache second = PricingSettingsCache.getInstance();
        assertSame(first, second);

        first.refresh(new BigDecimal("40.00"), new BigDecimal("15.00"), new BigDecimal("30.00"), new BigDecimal("20.00"));
        PricingSettingsCache.Snapshot snap = second.getSnapshot();
        assertThat(snap.baseFare()).isEqualByComparingTo("40.00");
        assertThat(snap.calculateCommission(new BigDecimal("200.00"))).isEqualByComparingTo("40.00");
    }

    @Test
    void fareCalculatorFactoryComputesBikeFareCorrectly() {
        FareCalculatorFactory factory = new FareCalculatorFactory();
        FareCalculator calc = factory.getCalculator(VehicleType.BIKE);
        BigDecimal fare = calc.calculateFare(new BigDecimal("5.00"), PricingSettingsCache.getInstance().getSnapshot());
        // 30 + (5 * 12) = 90.00
        assertThat(fare).isEqualByComparingTo("90.00");
    }

    @Test
    void fareCalculatorFactoryComputesCarFareCorrectly() {
        FareCalculatorFactory factory = new FareCalculatorFactory();
        FareCalculator calc = factory.getCalculator(VehicleType.CAR);
        BigDecimal fare = calc.calculateFare(new BigDecimal("4.50"), PricingSettingsCache.getInstance().getSnapshot());
        // 30 + (4.50 * 25) = 142.50
        assertThat(fare).isEqualByComparingTo("142.50");
    }

    @Test
    void fareCalculatorFactoryRejectsNullVehicleType() {
        FareCalculatorFactory factory = new FareCalculatorFactory();
        assertThatThrownBy(() -> factory.getCalculator(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void paymentProcessorFactoryCreatesCashPaymentRecord() {
        PaymentProcessorFactory factory = new PaymentProcessorFactory();
        Ride ride = Ride.builder().id(10L).fare(new BigDecimal("155.00")).build();
        Payment payment = factory.getProcessor(PaymentMethod.CASH).processPayment(ride);

        assertThat(payment.getMethod()).isEqualTo(PaymentMethod.CASH);
        assertThat(payment.getAmount()).isEqualByComparingTo("155.00");
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PAID);
    }

    @Test
    void distanceServiceAdapterComputesHaversineDistanceAcrossKhulna() {
        DistanceServiceAdapter adapter = new DistanceServiceAdapter(new LegacyGeoCalculator());
        // KUET Main Gate (22.9005, 89.5024) to Dakbangla More (22.8124, 89.5628) ~ 11.58 km
        BigDecimal km = adapter.calculateDistanceKm(22.9005, 89.5024, 22.8124, 89.5628);
        assertThat(km).isBetween(new BigDecimal("11.00"), new BigDecimal("12.20"));
    }

    @Test
    void distanceServiceAdapterReturnsZeroForIdenticalCoordinates() {
        DistanceServiceAdapter adapter = new DistanceServiceAdapter(new LegacyGeoCalculator());
        BigDecimal km = adapter.calculateDistanceKm(22.9005, 89.5024, 22.9005, 89.5024);
        assertThat(km).isEqualByComparingTo("0.00");
    }

    @Test
    void smsGatewayAdapterNormalizesPhoneNumbersForThirdPartyClient() {
        SmsGatewayAdapter adapter = new SmsGatewayAdapter(externalSmsClient);
        adapter.sendMessage("01711223344", "Driver is arriving");
        verify(externalSmsClient).dispatchThirdPartySms("+880", "1711223344", "Driver is arriving");
    }

    @Test
    void bridgeAcceptedNotificationPersistsViaInAppChannel() {
        InAppChannel channel = new InAppChannel(notificationRepository);
        User passenger = User.builder().id(1L).name("Ayesha").phone("01700000000").build();
        User driver = User.builder().id(2L).name("Kamrul").build();
        Ride ride = Ride.builder()
                .passenger(passenger)
                .driver(driver)
                .pickupPlace(Place.builder().name("KUET Main Gate").build())
                .dropoffPlace(Place.builder().name("Shibbari More").build())
                .build();

        new RideAcceptedNotification(channel).notifyPassenger(ride);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertThat(captor.getValue().getMessage()).contains("Kamrul accepted your trip");
    }

    @Test
    void bridgeCompletedAndCancelledNotificationsDeliverOverSmsChannel() {
        SmsGatewayAdapter smsAdapter = new SmsGatewayAdapter(externalSmsClient);
        SmsLogChannel smsChannel = new SmsLogChannel(smsAdapter);
        User passenger = User.builder().id(1L).name("Ayesha").phone("+8801799887766").build();
        Ride ride = Ride.builder()
                .passenger(passenger)
                .pickupPlace(Place.builder().name("Boyra").build())
                .dropoffPlace(Place.builder().name("Rupsha Ghat").build())
                .fare(new BigDecimal("180.00"))
                .cancelReason("Heavy rain")
                .build();

        new RideCompletedNotification(smsChannel).notifyPassenger(ride);
        new RideCancelledNotification(smsChannel).notifyPassenger(ride);

        verify(externalSmsClient).dispatchThirdPartySms(eq("+880"), eq("1799887766"), contains("Tk 180.00"));
        verify(externalSmsClient).dispatchThirdPartySms(eq("+880"), eq("1799887766"), contains("Heavy rain"));
    }

    @Test
    void vehicleTypeFlyweightFactoryReusesSharedImmutableInstances() {
        VehicleTypeFlyweightFactory factory = new VehicleTypeFlyweightFactory();
        VehicleTypeInfo bike1 = factory.getVehicleTypeInfo(VehicleType.BIKE);
        VehicleTypeInfo bike2 = factory.getVehicleTypeInfo(VehicleType.BIKE);
        VehicleTypeInfo car = factory.getVehicleTypeInfo(VehicleType.CAR);

        assertSame(bike1, bike2);
        assertThat(bike1.defaultSeats()).isEqualTo(1);
        assertThat(car.defaultSeats()).isEqualTo(4);
    }

    @Test
    void cachingPlaceServiceProxyCachesReadsAndInvalidatesOnWrite() {
        PlaceDto sample = PlaceDto.builder().id(1L).name("KUET Main Gate").active(true).build();
        when(realPlaceService.getActivePlaces()).thenReturn(List.of(sample));
        when(realPlaceService.createPlace(any())).thenReturn(sample);

        CachingPlaceServiceProxy proxy = new CachingPlaceServiceProxy(realPlaceService);
        proxy.getActivePlaces();
        proxy.getActivePlaces();
        verify(realPlaceService, times(1)).getActivePlaces();

        proxy.createPlace(PlaceDto.Request.builder().name("New Spot").latitude(22.8).longitude(89.5).build());
        proxy.getActivePlaces();
        verify(realPlaceService, times(2)).getActivePlaces();
    }

    @Test
    void rideServiceProxyBlocksUnauthorizedPassengerFromViewingAnotherUsersRide() {
        RideServiceProxy proxy = new RideServiceProxy(realRideService, authHelperService);
        User stranger = User.builder()
                .id(99L)
                .email("stranger@rideease.com")
                .roles(Set.of(Role.builder().name(RoleName.ROLE_PASSENGER).build()))
                .build();
        RideDto otherRide = RideDto.builder().id(5L).passengerId(1L).status(RideStatus.ACCEPTED).build();

        when(authHelperService.getCurrentUser()).thenReturn(stranger);
        when(realRideService.getRideById(5L)).thenReturn(otherRide);

        assertThatThrownBy(() -> proxy.getRideById(5L))
                .isInstanceOf(AccessDeniedException.class);
    }
}
