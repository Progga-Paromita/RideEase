package com.kuet.rideease.dto;

import com.kuet.rideease.entity.PaymentMethod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDto {
    private Long id;
    private String name;
    private String email;
    private String phone;
    private PaymentMethod preferredPayment;
    private boolean active;
    private List<String> userTypes;
    private LocalDateTime createdAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateRequest {
        @NotBlank(message = "Please enter your name.")
        @Size(max = 120, message = "Name must be at most 120 characters.")
        private String name;

        @NotBlank(message = "Please enter your phone number.")
        @Size(min = 6, max = 30, message = "Please enter a valid phone number.")
        private String phone;

        private PaymentMethod preferredPayment;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AccountStatusRequest {
        @NotNull(message = "Please specify whether the account is active.")
        private Boolean active;
    }
}
