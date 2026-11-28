package com.voyagecraft.auth.controller;

import com.voyagecraft.auth.dto.AuthDtos.AuthResponse;
import com.voyagecraft.auth.dto.AuthDtos.LoginRequest;
import com.voyagecraft.auth.dto.AuthDtos.RegisterRequest;
import com.voyagecraft.auth.dto.AuthDtos.TokenInfo;
import com.voyagecraft.auth.security.JwtService;
import com.voyagecraft.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;

    public AuthController(AuthService authService, JwtService jwtService) {
        this.authService = authService;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/validate")
    public TokenInfo validate(@RequestParam(name = "token", required = false) String token,
                              @RequestHeader(value = "Authorization", required = false) String authorization) {
        if ((token == null || token.isBlank()) && authorization != null && authorization.startsWith("Bearer ")) {
            token = authorization.substring(7);
        }
        if (token == null || token.isBlank()) {
            return new TokenInfo(false, null, null);
        }
        return jwtService.parse(token)
                .map(c -> new TokenInfo(true, c.getSubject(), c.get("role", String.class)))
                .orElse(new TokenInfo(false, null, null));
    }
}
