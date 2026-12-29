package com.civicpulse.service;

import com.civicpulse.dto.AuthDtos.LoginRequest;
import com.civicpulse.dto.AuthDtos.RegisterRequest;
import com.civicpulse.entity.Role;
import com.civicpulse.entity.User;
import com.civicpulse.exception.ConflictException;
import com.civicpulse.exception.UnauthorizedException;
import com.civicpulse.repository.UserRepository;
import com.civicpulse.security.JwtService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class AuthServiceTest {
    private final UserRepository repo = mock(UserRepository.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final JwtService jwt = new JwtService("test-secret", 3600000);
    private final AuthService svc = new AuthService(repo, encoder, jwt);

    @Test
    void registerHashesPasswordAndForcesCitizenRole() {
        when(repo.existsByEmailIgnoreCase("a@b.com")).thenReturn(false);
        when(repo.save(any(User.class))).thenAnswer(i -> { User u = i.getArgument(0); u.setId(7L); return u; });

        var res = svc.register(new RegisterRequest("Asha", "A@B.com", "secret123", ""));

        ArgumentCaptor<User> cap = ArgumentCaptor.forClass(User.class);
        verify(repo).save(cap.capture());
        assertThat(cap.getValue().getPasswordHash()).isNotEqualTo("secret123").startsWith("$2");
        assertThat(cap.getValue().getRole()).isEqualTo(Role.CITIZEN);
        assertThat(res.user().email()).isEqualTo("a@b.com");
        assertThat(jwt.parse(res.token()).get("role")).isEqualTo("CITIZEN");
    }

    @Test
    void duplicateEmailRejected() {
        when(repo.existsByEmailIgnoreCase("a@b.com")).thenReturn(true);
        assertThatThrownBy(() -> svc.register(new RegisterRequest("Asha", "a@b.com", "secret123", null)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void wrongPasswordRejected() {
        User u = new User();
        u.setId(1L);
        u.setEmail("a@b.com");
        u.setRole(Role.CITIZEN);
        u.setPasswordHash(encoder.encode("right123"));
        when(repo.findByEmailIgnoreCase("a@b.com")).thenReturn(Optional.of(u));
        assertThatThrownBy(() -> svc.login(new LoginRequest("a@b.com", "wrong123")))
                .isInstanceOf(UnauthorizedException.class);
        assertThat(svc.login(new LoginRequest("a@b.com", "right123")).token()).isNotBlank();
    }

    @Test
    void tamperedTokenIsInvalid() {
        String token = jwt.generateToken(1L, "a@b.com", "ADMIN");
        assertThat(jwt.parse(token + "x")).isNull();
        assertThat(new JwtService("other-secret", 1000).parse(token)).isNull();
    }
}
