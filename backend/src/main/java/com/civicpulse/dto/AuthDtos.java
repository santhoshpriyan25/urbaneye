package com.civicpulse.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "Full name is required") @Size(min = 2, max = 100) String fullName,
            @NotBlank(message = "Email is required") @Email(message = "Email is invalid") @Size(max = 150) String email,
            @NotBlank(message = "Password is required")
            @Size(min = 8, max = 72, message = "Password must be 8-72 characters")
            @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "Password must contain a letter and a number")
            String password,
            @Pattern(regexp = "^$|^[0-9+\\- ]{7,20}$", message = "Phone number is invalid") String phone) {}

    public record LoginRequest(
            @NotBlank(message = "Email is required") @Email String email,
            @NotBlank(message = "Password is required") String password) {}

    public record UserResponse(Long id, String fullName, String email, String phone, String role) {}

    public record AuthResponse(String token, long expiresInMs, UserResponse user) {}
}
