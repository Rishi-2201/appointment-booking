package com.example.booking.service;

import com.example.booking.dto.Dtos.*;
import com.example.booking.entity.*;
import com.example.booking.exception.ApiException;
import com.example.booking.repository.ProviderRepository;
import com.example.booking.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository users;
    private final ProviderRepository providers;
    private final PasswordEncoder encoder;
    private final JwtEncoder jwtEncoder;

    @Value("${app.jwt-hours}") private long jwtHours;

    /** Public sign-up always creates a CUSTOMER. */
    @Transactional
    public AuthResponse register(RegisterRequest r) {
        return respond(createUser(r.name(), r.email(), r.password(), Role.CUSTOMER));
    }

    @Transactional
    public User createUser(String name, String email, String password, Role role) {
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        if (users.findByEmailIgnoreCase(normalized).isPresent()) {
            throw ApiException.conflict("Email is already registered");
        }
        User u = new User();
        u.setName(name.trim());
        u.setEmail(normalized);
        u.setPasswordHash(encoder.encode(password));
        u.setRole(role);
        return users.save(u);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest r) {
        User u = users.findByEmailIgnoreCase(r.email().trim())
                .filter(x -> encoder.matches(r.password(), x.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Wrong email or password"));
        return respond(u);
    }

    private AuthResponse respond(User u) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(u.getId().toString())
                .claim("role", u.getRole().name())
                .issuedAt(now)
                .expiresAt(now.plus(Duration.ofHours(jwtHours)))
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        Long providerId = providers.findByUserId(u.getId()).map(Provider::getId).orElse(null);
        return new AuthResponse(token, u.getId(), u.getName(), u.getRole(), providerId);
    }
}
