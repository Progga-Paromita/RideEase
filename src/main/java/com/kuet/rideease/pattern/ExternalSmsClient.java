package com.kuet.rideease.pattern;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class ExternalSmsClient {

    public void dispatchThirdPartySms(String countryPrefix, String subscriberDigits, String payloadText) {
        log.info("[SMS-GATEWAY] Sent to {}{}: {}", countryPrefix, subscriberDigits, payloadText);
    }
}
