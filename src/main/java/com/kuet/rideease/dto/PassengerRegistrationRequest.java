package com.kuet.rideease.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PassengerRegistrationRequest {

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
}
