package com.kuet.rideease.pattern;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

// PATTERN: Adapter - Adapts the fake third-party ExternalSmsClient signature into our application's MessageSender interface.
@Component
@RequiredArgsConstructor
public class SmsGatewayAdapter implements MessageSender {

    private final ExternalSmsClient externalSmsClient;

    @Override
    public void sendMessage(String phoneNumber, String text) {
        String raw = phoneNumber == null ? "" : phoneNumber.trim();
        String prefix = "+880";
        String digits = raw;
        if (raw.startsWith("+880")) {
            digits = raw.substring(4);
        } else if (raw.startsWith("0")) {
            digits = raw.substring(1);
        }
        externalSmsClient.dispatchThirdPartySms(prefix, digits, text);
    }
}
