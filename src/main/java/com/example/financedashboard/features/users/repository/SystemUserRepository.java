package com.example.financedashboard.features.users.repository;

import com.example.financedashboard.features.users.domain.SystemUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SystemUserRepository extends JpaRepository<SystemUser, UUID> {
    Optional<SystemUser> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
}
