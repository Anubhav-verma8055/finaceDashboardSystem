package com.example.financedashboard.features.users.service;

import com.example.financedashboard.common.exception.DuplicateResourceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.example.financedashboard.common.exception.ResourceNotFoundException;
import com.example.financedashboard.common.model.UserRole;
import com.example.financedashboard.common.model.UserStatus;
import com.example.financedashboard.common.config.CacheConfig;
import com.example.financedashboard.event.CacheInvalidationEvent;
import com.example.financedashboard.features.users.domain.SystemUser;
import com.example.financedashboard.features.users.dto.UserRequests.*;
import com.example.financedashboard.features.users.repository.SystemUserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final SystemUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher eventPublisher;

    public UserService(SystemUserRepository userRepository, PasswordEncoder passwordEncoder, ApplicationEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.eventPublisher = eventPublisher;
    }

    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse create(CreateUserRequest request) {
        validateUniqueEmail(request.email(), null);
        SystemUser user = new SystemUser();
        user.setFullName(request.fullName().trim());
        user.setEmail(request.email().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setStatus(request.status());
        user.setRoles(new LinkedHashSet<>(request.roles()));
        UserResponse response = toResponse(userRepository.save(user));
        log.info("Created user {}", response.email());
        publishUserMutation();
        return response;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public UserResponse getById(UUID id) {
        return toResponse(findUser(id));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<UserResponse> listAll() {
        return userRepository.findAll().stream().map(this::toResponse).toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse update(UUID id, UpdateUserRequest request) {
        SystemUser user = findUser(id);
        validateUniqueEmail(request.email(), id);
        user.setFullName(request.fullName().trim());
        user.setEmail(request.email().trim());
        if (request.password() != null && !request.password().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        user.setStatus(request.status());
        user.setRoles(new LinkedHashSet<>(request.roles()));
        UserResponse response = toResponse(userRepository.save(user));
        log.info("Updated user {}", response.email());
        publishUserMutation();
        return response;
    }

    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse updateRoles(UUID id, UpdateUserRolesRequest request) {
        SystemUser user = findUser(id);
        user.setRoles(new LinkedHashSet<>(request.roles()));
        UserResponse response = toResponse(userRepository.save(user));
        log.info("Updated roles for user {}", response.email());
        publishUserMutation();
        return response;
    }

    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse updateStatus(UUID id, UpdateUserStatusRequest request) {
        SystemUser user = findUser(id);
        user.setStatus(request.status());
        UserResponse response = toResponse(userRepository.save(user));
        log.info("Updated status for user {}", response.email());
        publishUserMutation();
        return response;
    }

    private void publishUserMutation() {
        eventPublisher.publishEvent(new CacheInvalidationEvent(java.util.Set.of(CacheConfig.ACTIVE_USER_CACHE), false));
    }

    private SystemUser findUser(UUID id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }

    private void validateUniqueEmail(String email, UUID currentId) {
        userRepository.findByEmailIgnoreCase(email.trim()).ifPresent(existing -> {
            if (currentId == null || !existing.getId().equals(currentId)) {
                throw new DuplicateResourceException("A user with email '" + email + "' already exists");
            }
        });
    }

    private UserResponse toResponse(SystemUser user) {
        return new UserResponse(
                user.getId(), user.getFullName(), user.getEmail(), user.getStatus(), user.getRoles(),
                user.getCreatedAt() == null ? null : user.getCreatedAt().toString(),
                user.getUpdatedAt() == null ? null : user.getUpdatedAt().toString()
        );
    }
}
