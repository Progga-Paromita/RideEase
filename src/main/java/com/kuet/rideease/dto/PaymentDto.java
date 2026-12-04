package com.kuet.rideease.dto;

import com.kuet.rideease.entity.PaymentMethod;
import com.kuet.rideease.entity.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentDto {
    private Long id;
    private Long rideId;
    private PaymentMethod method;
    private BigDecimal amount;
    private PaymentStatus status;
    private LocalDateTime paidAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Request {
        @Builder.Default
        private PaymentMethod method = PaymentMethod.CASH;
    }
}
