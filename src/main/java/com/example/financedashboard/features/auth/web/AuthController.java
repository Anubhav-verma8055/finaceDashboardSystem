package com.example.financedashboard.features.auth.web;

import com.example.financedashboard.common.security.AuthenticatedUser;
import com.example.financedashboard.features.auth.dto.LoginRequests.*;
import com.example.financedashboard.features.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PostAuthorize;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate a user and issue a JWT")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        System.out.print("Login endpoint hit");
        return authService.login(request);
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    @PostAuthorize("returnObject.email() == authentication.name")
    @Operation(summary = "Return current authenticated user")
    public MeResponse me(@AuthenticationPrincipal AuthenticatedUser principal) {
        return authService.me(principal);
    }
}
