package com.kuet.rideease.repository;

import com.kuet.rideease.entity.Role;
import com.kuet.rideease.entity.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByName(RoleName name);
}
