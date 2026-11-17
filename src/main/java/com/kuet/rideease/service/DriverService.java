package com.kuet.rideease.service;

import com.kuet.rideease.dto.DriverDto;
import com.kuet.rideease.dto.DriverRegistrationRequest;
import com.kuet.rideease.dto.RatingDto;
import com.kuet.rideease.dto.RideDto;
import com.kuet.rideease.entity.*;
import com.kuet.rideease.exception.DuplicateResourceException;
import com.kuet.rideease.exception.ResourceNotFoundException;
import com.kuet.rideease.pattern.VehicleTypeFlyweightFactory;
import com.kuet.rideease.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class DriverService {

    private final DriverProfileRepository driverProfileRepository;
    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RideRepository rideRepository;
    private final RatingRepository ratingRepository;
    private final PaymentRepository paymentRepository;
    private final VehicleTypeFlyweightFactory vehicleTypeFlyweightFactory;
    private final AuthHelperService authHelperService;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public DriverDto registerDriver(DriverRegistrationRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email already exists.");
        }
        if (driverProfileRepository.existsByLicenseNumberIgnoreCase(request.getLicenseNumber().trim())) {
            throw new DuplicateResourceException("This driving license number is already registered.");
        }
        if (driverProfileRepository.existsByNationalIdIgnoreCase(request.getNationalId().trim())) {
            throw new DuplicateResourceException("This National ID is already registered.");
        }
        if (vehicleRepository.existsByPlateNumberIgnoreCase(request.getPlateNumber().trim())) {
            throw new DuplicateResourceException("This vehicle plate number is already registered.");
        }

        Role driverRole = roleRepository.findByName(RoleName.ROLE_DRIVER)
                .orElseThrow(() -> new ResourceNotFoundException("Driver account type is not configured."));

        User user = userRepository.save(User.builder()
                .name(request.getName().trim())
                .email(normalizedEmail)
                .phone(request.getPhone().trim())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .preferredPayment(PaymentMethod.CASH)
                .active(true)
                .createdAt(LocalDateTime.now())
                .roles(new HashSet<>(Set.of(driverRole)))
                .build());

        DriverProfile profile = DriverProfile.builder()
                .user(user)
                .licenseNumber(request.getLicenseNumber().trim())
                .nationalId(request.getNationalId().trim())
                .approvalStatus(ApprovalStatus.PENDING)
                .online(false)
                .createdAt(LocalDateTime.now())
                .build();

        Vehicle vehicle = Vehicle.builder()
                .driverProfile(profile)
                .model(request.getVehicleModel().trim())
                .plateNumber(request.getPlateNumber().trim())
                .seatCount(request.getSeatCount())
                .vehicleType(request.getVehicleType())
                .build();

        profile.getVehicles().add(vehicle);
        DriverProfile saved = driverProfileRepository.save(profile);
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public List<DriverDto> getAllDrivers() {
        return driverProfileRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public List<DriverDto> getPendingDrivers() {
        return driverProfileRepository.findByApprovalStatusOrderByCreatedAtDesc(ApprovalStatus.PENDING)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public DriverDto getDriverById(Long driverProfileId) {
        DriverProfile profile = getDriverProfileEntity(driverProfileId);
        requireDriverOwnerOrAdmin(profile);
        return toDto(profile);
    }

    @Transactional(readOnly = true)
    public DriverDto getDriverByUserId(Long userId) {
        DriverProfile profile = driverProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver details not found."));
        requireDriverOwnerOrAdmin(profile);
        return toDto(profile);
    }

    @Transactional(readOnly = true)
    public DriverProfile getDriverProfileByUserId(Long userId) {
        return driverProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver details not found."));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public DriverDto updateApproval(Long driverProfileId, DriverDto.ApprovalRequest request) {
        DriverProfile profile = getDriverProfileEntity(driverProfileId);
        if (request.getStatus() == ApprovalStatus.REJECTED
                && (request.getReason() == null || request.getReason().isBlank())) {
            throw new IllegalArgumentException("Please enter a reason when declining a driver application.");
        }
        profile.setApprovalStatus(request.getStatus());
        if (request.getStatus() == ApprovalStatus.APPROVED) {
            profile.setRejectionReason(null);
        } else {
            profile.setRejectionReason(request.getReason() != null ? request.getReason().trim() : null);
            profile.setOnline(false);
        }
        return toDto(driverProfileRepository.save(profile));
    }

    @Transactional
    @PreAuthorize("hasAnyRole('DRIVER', 'ADMIN')")
    public DriverDto updateAvailability(Long driverProfileId, boolean online) {
        DriverProfile profile = getDriverProfileEntity(driverProfileId);
        requireDriverOwnerOrAdmin(profile);
        if (profile.getApprovalStatus() != ApprovalStatus.APPROVED) {
            throw new AccessDeniedException("Your application is still being reviewed.");
        }
        profile.setOnline(online);
        return toDto(driverProfileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('DRIVER', 'ADMIN')")
    public DriverDto.EarningsSummary getDriverEarnings(Long driverProfileId) {
        DriverProfile profile = getDriverProfileEntity(driverProfileId);
        requireDriverOwnerOrAdmin(profile);

        Long driverUserId = profile.getUser().getId();
        List<Ride> completedRides = rideRepository.findByDriverIdAndStatusOrderByCompletedAtDesc(
                driverUserId, RideStatus.COMPLETED);

        BigDecimal totalGross = completedRides.stream()
                .map(Ride::getFare)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal totalCommission = completedRides.stream()
                .map(Ride::getCommissionAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal totalKept = completedRides.stream()
                .map(Ride::getDriverEarning)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        double avgRating = getAverageRatingForUser(driverUserId);
        List<RatingDto> reviews = getDriverRatingsInternal(driverUserId);

        List<RideDto> tripDtos = completedRides.stream()
                .map(r -> RideDto.builder()
                        .id(r.getId())
                        .passengerId(r.getPassenger().getId())
                        .passengerName(r.getPassenger().getName())
                        .driverId(driverUserId)
                        .driverName(profile.getUser().getName())
                        .pickupPlaceId(r.getPickupPlace().getId())
                        .pickupPlaceName(r.getPickupPlace().getName())
                        .dropoffPlaceId(r.getDropoffPlace().getId())
                        .dropoffPlaceName(r.getDropoffPlace().getName())
                        .vehicleType(r.getVehicleType())
                        .vehicleLabel(vehicleTypeFlyweightFactory.getVehicleTypeInfo(r.getVehicleType()).label())
                        .distanceKm(r.getDistanceKm())
                        .fare(r.getFare())
                        .commissionAmount(r.getCommissionAmount())
                        .driverEarning(r.getDriverEarning())
                        .status(r.getStatus())
                        .statusText(r.getStatus().getFriendlyText())
                        .paid(paymentRepository.existsByRideId(r.getId()))
                        .rated(ratingRepository.existsByRideId(r.getId()))
                        .requestedAt(r.getRequestedAt())
                        .completedAt(r.getCompletedAt())
                        .build())
                .toList();

        return DriverDto.EarningsSummary.builder()
                .driverProfileId(profile.getId())
                .driverUserId(driverUserId)
                .completedTripsCount(completedRides.size())
                .totalGrossFare(totalGross)
                .totalPlatformCommission(totalCommission)
                .totalAmountKept(totalKept)
                .averageRating(avgRating)
                .completedTrips(tripDtos)
                .recentReviews(reviews)
                .build();
    }

    @Transactional(readOnly = true)
    public List<RatingDto> getDriverRatings(Long driverProfileId) {
        DriverProfile profile = getDriverProfileEntity(driverProfileId);
        return getDriverRatingsInternal(profile.getUser().getId());
    }

    private List<RatingDto> getDriverRatingsInternal(Long driverUserId) {
        return ratingRepository.findByDriverIdOrderByCreatedAtDesc(driverUserId)
                .stream()
                .map(rating -> RatingDto.builder()
                        .id(rating.getId())
                        .rideId(rating.getRide().getId())
                        .passengerId(rating.getPassenger().getId())
                        .passengerName(rating.getPassenger().getName())
                        .driverId(rating.getDriver().getId())
                        .stars(rating.getStars())
                        .comment(rating.getComment())
                        .createdAt(rating.getCreatedAt())
                        .build())
                .toList();
    }

    private DriverProfile getDriverProfileEntity(Long driverProfileId) {
        return driverProfileRepository.findById(driverProfileId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver application not found."));
    }

    private void requireDriverOwnerOrAdmin(DriverProfile profile) {
        User current = authHelperService.getCurrentUser();
        if (!current.hasRole(RoleName.ROLE_ADMIN) && !current.getId().equals(profile.getUser().getId())) {
            throw new AccessDeniedException("You don't have access to this page.");
        }
    }

    private double getAverageRatingForUser(Long driverUserId) {
        Double avg = ratingRepository.getAverageStarsByDriverId(driverUserId);
        if (avg == null) {
            return 0.0;
        }
        return BigDecimal.valueOf(avg).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    public DriverDto toDto(DriverProfile profile) {
        Vehicle v = profile.getPrimaryVehicle();
        return DriverDto.builder()
                .id(profile.getId())
                .userId(profile.getUser().getId())
                .name(profile.getUser().getName())
                .email(profile.getUser().getEmail())
                .phone(profile.getUser().getPhone())
                .userActive(profile.getUser().isActive())
                .licenseNumber(profile.getLicenseNumber())
                .nationalId(profile.getNationalId())
                .approvalStatus(profile.getApprovalStatus())
                .approvalStatusText(profile.getApprovalStatus().getFriendlyText())
                .rejectionReason(profile.getRejectionReason())
                .online(profile.isOnline())
                .vehicleModel(v != null ? v.getModel() : null)
                .plateNumber(v != null ? v.getPlateNumber() : null)
                .seatCount(v != null ? v.getSeatCount() : null)
                .vehicleType(v != null ? v.getVehicleType() : null)
                .vehicleLabel(v != null ? vehicleTypeFlyweightFactory.getVehicleTypeInfo(v.getVehicleType()).label() : null)
                .averageRating(getAverageRatingForUser(profile.getUser().getId()))
                .createdAt(profile.getCreatedAt())
                .build();
    }
}
