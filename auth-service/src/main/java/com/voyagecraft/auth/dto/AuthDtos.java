package com.voyagecraft.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 30) String username,
            @NotBlank @Size(min = 6, max = 64) String password,
            @NotBlank String fullName,
            @NotBlank @Email String email) {
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    public record AuthResponse(String token, String tokenType, String username, String role, long expiresInMs) {
    }

    public record TokenInfo(boolean valid, String username, String role) {
    }
}
