package com.example.financedashboard.features.users.service;

import com.example.financedashboard.common.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.example.financedashboard.common.model.UserStatus;
import com.example.financedashboard.features.users.domain.SystemUser;
import com.example.financedashboard.features.users.repository.SystemUserRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.example.financedashboard.common.config.CacheConfig.ACTIVE_USER_CACHE;

@Service
public class UserLookupService {

    private static final Logger log = LoggerFactory.getLogger(UserLookupService.class);

    private final SystemUserRepository userRepository;

    public UserLookupService(SystemUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = ACTIVE_USER_CACHE, key = "#email.trim().toLowerCase()")
    public SystemUser findActiveUserByEmail(String email) {
        log.debug("Looking up active user by email={}", email);
        return userRepository.findByEmailIgnoreCase(email.trim())
                .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Active user not found: " + email));
    }

    @Transactional(readOnly = true)
    public SystemUser findById(java.util.UUID id) {
        log.debug("Looking up user by id={}", id);
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }
}
