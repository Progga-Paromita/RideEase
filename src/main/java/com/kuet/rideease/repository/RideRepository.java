package com.kuet.rideease.repository;

import com.kuet.rideease.entity.Ride;
import com.kuet.rideease.entity.RideStatus;
import com.kuet.rideease.entity.VehicleType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RideRepository extends JpaRepository<Ride, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Ride r WHERE r.id = :id")
    Optional<Ride> findByIdForUpdate(@Param("id") Long id);

    List<Ride> findByPassengerIdOrderByRequestedAtDesc(Long passengerId);

    List<Ride> findByDriverIdOrderByRequestedAtDesc(Long driverId);

    List<Ride> findByDriverIdAndStatusOrderByCompletedAtDesc(Long driverId, RideStatus status);

    Optional<Ride> findFirstByPassengerIdAndStatusInOrderByRequestedAtDesc(Long passengerId, Collection<RideStatus> statuses);

    Optional<Ride> findFirstByDriverIdAndStatusInOrderByRequestedAtDesc(Long driverId, Collection<RideStatus> statuses);

    @Query("""
            SELECT r FROM Ride r
            WHERE r.status = com.kuet.rideease.entity.RideStatus.PENDING
              AND (:vehicleType IS NULL OR r.vehicleType = :vehicleType)
              AND NOT EXISTS (
                  SELECT rr FROM RideRejection rr
                  WHERE rr.ride.id = r.id AND rr.driver.id = :driverUserId
              )
            ORDER BY r.requestedAt DESC
            """)
    List<Ride> findAvailablePendingRidesForDriver(@Param("driverUserId") Long driverUserId,
                                                  @Param("vehicleType") VehicleType vehicleType);

    List<Ride> findAllByOrderByRequestedAtDesc();

    long countByStatusIn(Collection<RideStatus> statuses);

    long countByStatus(RideStatus status);

    @Query("SELECT COALESCE(SUM(r.commissionAmount), 0) FROM Ride r WHERE r.status = com.kuet.rideease.entity.RideStatus.COMPLETED")
    BigDecimal sumPlatformCommissionCompleted();

    @Query("SELECT COALESCE(SUM(r.fare), 0) FROM Ride r WHERE r.status = com.kuet.rideease.entity.RideStatus.COMPLETED")
    BigDecimal sumGrossFareCompleted();

    boolean existsByPickupPlaceIdOrDropoffPlaceId(Long pickupPlaceId, Long dropoffPlaceId);
}
