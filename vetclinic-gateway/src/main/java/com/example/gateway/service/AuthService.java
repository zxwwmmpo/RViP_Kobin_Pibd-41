package com.example.gateway.service;

import com.example.gateway.dto.LoginRequest;
import com.example.gateway.dto.RefreshTokenRequest;
import com.example.gateway.dto.TokenResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public AuthService(AuthenticationManager authenticationManager, JwtService jwtService, RefreshTokenService refreshTokenService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }

    public TokenResponse login(LoginRequest request) {

        if (request.username() == null || request.username().isBlank() || request.password() == null || request.password().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Логин и пароль обязательны");
        }

        Authentication authentication;

        try {
            var credentials = UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password());
            authentication = authenticationManager.authenticate(credentials);
        } catch (AuthenticationException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Неверный логин или пароль");
        }

        var session = refreshTokenService.create(authentication.getName());

        return createTokenResponse(session);
    }

    public TokenResponse refresh(RefreshTokenRequest request) {

        var session = refreshTokenService.rotate(request.refreshToken());

        return createTokenResponse(session);
    }

    public void logout(RefreshTokenRequest request) {
        refreshTokenService.revoke(request.refreshToken());
    }

    private TokenResponse createTokenResponse(RefreshTokenService.RefreshSession session) {

        String accessToken = jwtService.generateAccessToken(session.username(), session.sessionId());

        return new TokenResponse(accessToken, session.refreshToken(), "Bearer", jwtService.getAccessTokenTtlSeconds());
    }
}