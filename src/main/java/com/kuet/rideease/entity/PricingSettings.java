package com.kuet.rideease.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "pricing_settings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PricingSettings {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "base_fare", precision = 10, scale = 2, nullable = false)
    private BigDecimal baseFare;

    @Column(name = "bike_per_km", precision = 10, scale = 2, nullable = false)
    private BigDecimal bikePerKm;

    @Column(name = "car_per_km", precision = 10, scale = 2, nullable = false)
    private BigDecimal carPerKm;

    @Column(name = "commission_percent", precision = 5, scale = 2, nullable = false)
    private BigDecimal commissionPercent;

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();
}
