package com.civicpulse.service;

import com.civicpulse.dto.AuthDtos.*;
import com.civicpulse.entity.Role;
import com.civicpulse.entity.User;
import com.civicpulse.exception.ConflictException;
import com.civicpulse.exception.NotFoundException;
import com.civicpulse.exception.UnauthorizedException;
import com.civicpulse.repository.UserRepository;
import com.civicpulse.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        User u = new User();
        u.setFullName(req.fullName().trim());
        u.setEmail(email);
        u.setPhone(req.phone() == null || req.phone().isBlank() ? null : req.phone().trim());
        u.setPasswordHash(encoder.encode(req.password()));
        u.setRole(Role.CITIZEN); // public registration can never create admins
        users.save(u);
        return toAuth(u);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        User u = users.findByEmailIgnoreCase(req.email().trim())
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));
        if (!encoder.matches(req.password(), u.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }
        return toAuth(u);
    }

    @Transactional(readOnly = true)
    public UserResponse me(Long userId) {
        return toUser(users.findById(userId).orElseThrow(() -> new NotFoundException("User not found")));
    }

    private AuthResponse toAuth(User u) {
        return new AuthResponse(jwt.generateToken(u.getId(), u.getEmail(), u.getRole().name()),
                jwt.getExpirationMs(), toUser(u));
    }

    public static UserResponse toUser(User u) {
        return new UserResponse(u.getId(), u.getFullName(), u.getEmail(), u.getPhone(), u.getRole().name());
    }
}
