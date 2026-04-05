package com.example.financedashboard.features.auth.service;

import com.example.financedashboard.common.exception.InvalidBusinessRuleException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.example.financedashboard.common.security.AuthenticatedUser;
import com.example.financedashboard.common.security.JwtService;
import com.example.financedashboard.features.auth.dto.LoginRequests.*;
import com.example.financedashboard.features.users.domain.SystemUser;
import com.example.financedashboard.features.users.service.UserLookupService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserLookupService userLookupService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserLookupService userLookupService, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userLookupService = userLookupService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        SystemUser user = userLookupService.findActiveUserByEmail(request.email().trim());
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            log.warn("Authentication failed for user {}", user.getEmail());
            throw new InvalidBusinessRuleException("Invalid credentials");
        }
        String token = jwtService.generateToken(user);
        log.info("Authentication succeeded for user {}", user.getEmail());
        return new AuthResponse(token, "Bearer", user.getEmail(), user.getFullName(), user.getRoles().stream().map(Enum::name).collect(java.util.stream.Collectors.toSet()));
    }

    @Transactional(readOnly = true)
    public MeResponse me(AuthenticatedUser user) {
        return new MeResponse(user.email(), user.fullName(), user.roles().stream().map(Enum::name).collect(java.util.stream.Collectors.toSet()));
    }
}
