package com.kuet.rideease.pattern;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.concurrent.atomic.AtomicReference;

// PATTERN: Singleton - Ensures a single thread-safe in-memory snapshot of active fare and commission settings across the application, refreshed when an admin updates pricing.
public final class PricingSettingsCache {

    public record Snapshot(
            BigDecimal baseFare,
            BigDecimal bikePerKm,
            BigDecimal carPerKm,
            BigDecimal commissionPercent
    ) {
        public BigDecimal calculateCommission(BigDecimal fare) {
            return fare.multiply(commissionPercent)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        }
    }

    private static final PricingSettingsCache INSTANCE = new PricingSettingsCache();

    private final AtomicReference<Snapshot> current = new AtomicReference<>(
            new Snapshot(
                    new BigDecimal("30.00"),
                    new BigDecimal("12.00"),
                    new BigDecimal("25.00"),
                    new BigDecimal("15.00")
            )
    );

    private PricingSettingsCache() {
    }

    public static PricingSettingsCache getInstance() {
        return INSTANCE;
    }

    public Snapshot getSnapshot() {
        return current.get();
    }

    public void refresh(BigDecimal baseFare, BigDecimal bikePerKm, BigDecimal carPerKm, BigDecimal commissionPercent) {
        current.set(new Snapshot(
                baseFare.setScale(2, RoundingMode.HALF_UP),
                bikePerKm.setScale(2, RoundingMode.HALF_UP),
                carPerKm.setScale(2, RoundingMode.HALF_UP),
                commissionPercent.setScale(2, RoundingMode.HALF_UP)
        ));
    }
}
