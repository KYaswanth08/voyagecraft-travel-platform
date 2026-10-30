package com.voyagecraft.auth.service;

import com.voyagecraft.auth.dto.AuthDtos.AuthResponse;
import com.voyagecraft.auth.dto.AuthDtos.LoginRequest;
import com.voyagecraft.auth.dto.AuthDtos.RegisterRequest;
import com.voyagecraft.auth.model.AppUser;
import com.voyagecraft.auth.repository.UserRepository;
import com.voyagecraft.auth.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwtService) {
        this.users = users;
        this.encoder = encoder;
        this.jwtService = jwtService;
    }

    public AuthResponse register(RegisterRequest request) {
        if (users.existsByUsername(request.username())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already taken");
        }
        AppUser user = users.save(new AppUser(request.username(), encoder.encode(request.password()),
                request.fullName(), request.email(), "TRAVELER"));
        return toResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        AppUser user = users.findByUsername(request.username())
                .filter(u -> encoder.matches(request.password(), u.getPassword()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password"));
        return toResponse(user);
    }

    private AuthResponse toResponse(AppUser user) {
        String token = jwtService.generateToken(user.getUsername(), user.getRole());
        return new AuthResponse(token, "Bearer", user.getUsername(), user.getRole(), jwtService.getExpirationMs());
    }
}
