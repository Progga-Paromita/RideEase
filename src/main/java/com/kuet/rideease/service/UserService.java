package com.kuet.rideease.service;

import com.kuet.rideease.dto.NotificationDto;
import com.kuet.rideease.dto.PassengerRegistrationRequest;
import com.kuet.rideease.dto.UserDto;
import com.kuet.rideease.entity.*;
import com.kuet.rideease.exception.DuplicateResourceException;
import com.kuet.rideease.exception.ResourceNotFoundException;
import com.kuet.rideease.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final NotificationRepository notificationRepository;
    private final AuthHelperService authHelperService;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UserDto registerPassenger(PassengerRegistrationRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email already exists.");
        }
        Role passengerRole = roleRepository.findByName(RoleName.ROLE_PASSENGER)
                .orElseThrow(() -> new ResourceNotFoundException("Passenger account type is not configured."));

        User user = User.builder()
                .name(request.getName().trim())
                .email(normalizedEmail)
                .phone(request.getPhone().trim())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .preferredPayment(PaymentMethod.CASH)
                .active(true)
                .createdAt(LocalDateTime.now())
                .roles(new HashSet<>(Set.of(passengerRole)))
                .build();

        return toDto(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserDto> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserDto getUserById(Long id) {
        authHelperService.requireSelfOrAdmin(id);
        return toDto(getUserEntityById(id));
    }

    @Transactional(readOnly = true)
    public User getUserEntityById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
    }

    @Transactional
    public UserDto updateProfile(Long id, UserDto.UpdateRequest request) {
        authHelperService.requireSelfOrAdmin(id);
        User user = getUserEntityById(id);
        user.setName(request.getName().trim());
        user.setPhone(request.getPhone().trim());
        if (request.getPreferredPayment() != null) {
            user.setPreferredPayment(request.getPreferredPayment());
        }
        return toDto(userRepository.save(user));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public UserDto updateAccountStatus(Long id, boolean active) {
        User user = getUserEntityById(id);
        user.setActive(active);
        return toDto(userRepository.save(user));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteUser(Long id) {
        User user = getUserEntityById(id);
        userRepository.delete(user);
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> getRecentNotifications(Long userId) {
        authHelperService.requireSelfOrAdmin(userId);
        return notificationRepository.findTop10ByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(n -> NotificationDto.builder()
                        .id(n.getId())
                        .message(n.getMessage())
                        .readFlag(n.isReadFlag())
                        .createdAt(n.getCreatedAt())
                        .build())
                .toList();
    }

    public UserDto toDto(User user) {
        List<String> friendlyTypes = user.getRoles().stream()
                .map(r -> switch (r.getName()) {
                    case ROLE_ADMIN -> "Admin";
                    case ROLE_DRIVER -> "Driver";
                    case ROLE_PASSENGER -> "Passenger";
                })
                .sorted()
                .toList();

        return UserDto.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .preferredPayment(user.getPreferredPayment())
                .active(user.isActive())
                .userTypes(friendlyTypes)
                .createdAt(user.getCreatedAt())
                .build();
    }
}
