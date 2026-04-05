package com.example.financedashboard.features.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class LoginRequests {
    public record LoginRequest(
            @Email @NotBlank String email,
            @NotBlank String password
    ) { }

    public record AuthResponse(
            String accessToken,
            String tokenType,
            String email,
            String fullName,
            java.util.Set<String> roles
    ) { }

    public record MeResponse(
            String email,
            String fullName,
            java.util.Set<String> roles
    ) { }
}
