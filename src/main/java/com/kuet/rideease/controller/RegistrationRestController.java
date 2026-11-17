package com.kuet.rideease.controller;

import com.kuet.rideease.dto.DriverDto;
import com.kuet.rideease.dto.DriverRegistrationRequest;
import com.kuet.rideease.dto.PassengerRegistrationRequest;
import com.kuet.rideease.dto.UserDto;
import com.kuet.rideease.service.DriverService;
import com.kuet.rideease.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class RegistrationRestController {

    private final UserService userService;
    private final DriverService driverService;

    @PostMapping("/passengers")
    public ResponseEntity<UserDto> registerPassenger(@Valid @RequestBody PassengerRegistrationRequest request) {
        UserDto created = userService.registerPassenger(request);
        return ResponseEntity
                .created(URI.create("/api/users/" + created.getId()))
                .body(created);
    }

    @PostMapping("/drivers")
    public ResponseEntity<DriverDto> registerDriver(@Valid @RequestBody DriverRegistrationRequest request) {
        DriverDto created = driverService.registerDriver(request);
        return ResponseEntity
                .created(URI.create("/api/drivers/" + created.getId()))
                .body(created);
    }
}
