package com.kuet.rideease.pattern;

import com.kuet.rideease.entity.PaymentMethod;
import org.springframework.stereotype.Component;

// PATTERN: Factory - Returns a PaymentProcessor for the requested payment method (currently Cash, extensible to mobile wallets or cards).
@Component
public class PaymentProcessorFactory {

    private final PaymentProcessor cashProcessor = new CashPaymentProcessor();

    public PaymentProcessor getProcessor(PaymentMethod method) {
        PaymentMethod effectiveMethod = method == null ? PaymentMethod.CASH : method;
        return switch (effectiveMethod) {
            case CASH -> cashProcessor;
        };
    }
}
