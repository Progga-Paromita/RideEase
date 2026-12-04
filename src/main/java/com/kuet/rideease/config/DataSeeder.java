package com.kuet.rideease.config;

import com.kuet.rideease.entity.*;
import com.kuet.rideease.repository.DriverProfileRepository;
import com.kuet.rideease.repository.RoleRepository;
import com.kuet.rideease.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Slf4j
@Component
@Profile("!test")
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final DriverProfileRepository driverProfileRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        Role adminRole = roleRepository.findByName(RoleName.ROLE_ADMIN).orElseThrow();
        Role passengerRole = roleRepository.findByName(RoleName.ROLE_PASSENGER).orElseThrow();
        Role driverRole = roleRepository.findByName(RoleName.ROLE_DRIVER).orElseThrow();

        if (!userRepository.existsByEmailIgnoreCase("admin@rideease.com")) {
            userRepository.save(User.builder()
                    .name("RideEase Admin")
                    .email("admin@rideease.com")
                    .phone("01711000001")
                    .passwordHash(passwordEncoder.encode("Admin@123"))
                    .preferredPayment(PaymentMethod.CASH)
                    .active(true)
                    .createdAt(LocalDateTime.now())
                    .roles(new HashSet<>(Set.of(adminRole)))
                    .build());
            log.info("Seeded demo admin account: admin@rideease.com");
        }

        if (!userRepository.existsByEmailIgnoreCase("passenger@rideease.com")) {
            userRepository.save(User.builder()
                    .name("Tanvir Ahmed")
                    .email("passenger@rideease.com")
                    .phone("01711000002")
                    .passwordHash(passwordEncoder.encode("Passenger@123"))
                    .preferredPayment(PaymentMethod.CASH)
                    .active(true)
                    .createdAt(LocalDateTime.now())
                    .roles(new HashSet<>(Set.of(passengerRole)))
                    .build());
            log.info("Seeded demo passenger account: passenger@rideease.com");
        }

        if (!userRepository.existsByEmailIgnoreCase("driver@rideease.com")) {
            User driverUser = userRepository.save(User.builder()
                    .name("Kamrul Hasan")
                    .email("driver@rideease.com")
                    .phone("01711000003")
                    .passwordHash(passwordEncoder.encode("Driver@123"))
                    .preferredPayment(PaymentMethod.CASH)
                    .active(true)
                    .createdAt(LocalDateTime.now())
                    .roles(new HashSet<>(Set.of(driverRole)))
                    .build());

            DriverProfile profile = DriverProfile.builder()
                    .user(driverUser)
                    .licenseNumber("KHL-DL-202601")
                    .nationalId("1992471002345")
                    .approvalStatus(ApprovalStatus.APPROVED)
                    .online(true)
                    .createdAt(LocalDateTime.now())
                    .build();

            Vehicle vehicle = Vehicle.builder()
                    .driverProfile(profile)
                    .model("Toyota Corolla Axio")
                    .plateNumber("KHULNA-GA-11-2045")
                    .seatCount(4)
                    .vehicleType(VehicleType.CAR)
                    .build();

            profile.getVehicles().add(vehicle);
            driverProfileRepository.save(profile);
            log.info("Seeded demo approved driver account: driver@rideease.com");
        }
    }
}
