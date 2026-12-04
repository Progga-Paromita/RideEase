package com.kuet.rideease.pattern;

import com.kuet.rideease.entity.Payment;
import com.kuet.rideease.entity.Ride;

public interface PaymentProcessor {
    Payment processPayment(Ride ride);
}
