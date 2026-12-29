package com.civicpulse.security;

import com.civicpulse.entity.Role;

/** Authenticated user stored in the SecurityContext. */
public record UserPrincipal(Long id, String email, Role role) {
    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
