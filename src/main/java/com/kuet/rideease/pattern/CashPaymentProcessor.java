package com.kuet.rideease.pattern;

import com.kuet.rideease.entity.Payment;
import com.kuet.rideease.entity.PaymentMethod;
import com.kuet.rideease.entity.PaymentStatus;
import com.kuet.rideease.entity.Ride;

import java.time.LocalDateTime;

public class CashPaymentProcessor implements PaymentProcessor {

    @Override
    public Payment processPayment(Ride ride) {
        return Payment.builder()
                .ride(ride)
                .method(PaymentMethod.CASH)
                .amount(ride.getFare())
                .status(PaymentStatus.PAID)
                .paidAt(LocalDateTime.now())
                .build();
    }
}
