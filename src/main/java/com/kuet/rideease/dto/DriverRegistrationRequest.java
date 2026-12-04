package com.kuet.rideease.dto;

import com.kuet.rideease.entity.VehicleType;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DriverRegistrationRequest {

    @NotBlank(message = "Please enter your full name.")
    @Size(max = 120, message = "Name must be at most 120 characters.")
    private String name;

    @NotBlank(message = "Please enter your email address.")
    @Email(message = "Please enter a valid email address.")
    private String email;

    @NotBlank(message = "Please enter your phone number.")
    @Size(min = 6, max = 30, message = "Please enter a valid phone number.")
    private String phone;

    @NotBlank(message = "Please choose a password.")
    @Size(min = 6, max = 100, message = "Password must be at least 6 characters long.")
    private String password;

    @NotBlank(message = "Please enter your driving license number.")
    @Size(max = 60, message = "License number is too long.")
    private String licenseNumber;

    @NotBlank(message = "Please enter your National ID number.")
    @Size(max = 60, message = "National ID number is too long.")
    private String nationalId;

    @NotBlank(message = "Please enter your vehicle model.")
    @Size(max = 120, message = "Vehicle model is too long.")
    private String vehicleModel;

    @NotBlank(message = "Please enter your vehicle plate number.")
    @Size(max = 50, message = "Plate number is too long.")
    private String plateNumber;

    @NotNull(message = "Please enter the seat count.")
    @Min(value = 1, message = "Seat count must be at least 1.")
    @Max(value = 10, message = "Seat count cannot exceed 10.")
    private Integer seatCount;

    @NotNull(message = "Please choose a vehicle type.")
    private VehicleType vehicleType;
}
