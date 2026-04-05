package com.example.financedashboard.features.users.dto;

import com.example.financedashboard.common.model.UserRole;
import com.example.financedashboard.common.model.UserStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;
import java.util.UUID;

public class UserRequests {

    public record CreateUserRequest(
            @NotBlank @Size(max = 120) String fullName,
            @Email @NotBlank @Size(max = 150) String email,
            @NotBlank @Size(min = 8, max = 100) String password,
            @NotNull UserStatus status,
            @NotEmpty Set<UserRole> roles
    ) { }

    public record UpdateUserRequest(
            @NotBlank @Size(max = 120) String fullName,
            @Email @NotBlank @Size(max = 150) String email,
            @Size(min = 8, max = 100) String password,
            @NotNull UserStatus status,
            @NotEmpty Set<UserRole> roles
    ) { }

    public record UpdateUserRolesRequest(@NotEmpty Set<UserRole> roles) { }

    public record UpdateUserStatusRequest(@NotNull UserStatus status) { }

    public record UserResponse(
            UUID id,
            String fullName,
            String email,
            UserStatus status,
            Set<UserRole> roles,
            String createdAt,
            String updatedAt
    ) { }
}
