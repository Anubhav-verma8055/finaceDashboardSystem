package com.example.financedashboard.common.security;

import com.example.financedashboard.common.model.UserRole;

import java.security.Principal;
import java.util.Set;
import java.util.UUID;

public record AuthenticatedUser(UUID id, String fullName, String email, Set<UserRole> roles) implements Principal {
    @Override
    public String getName() {
        return email;
    }
}
