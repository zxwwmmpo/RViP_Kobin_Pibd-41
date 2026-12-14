package com.example.gateway.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private static final int TOKEN_SIZE = 32;
    private static final int MAX_ROTATIONS = 2048;

    private final SecureRandom secureRandom = new SecureRandom();
    private final Duration refreshTokenTtl;

    private final Set<String> usedTokenHashes = new HashSet<>();

    private String sessionId;
    private String username;
    private String currentTokenHash;
    private Instant expiresAt;

    public RefreshTokenService(@Value("${auth.jwt.refresh-token-ttl}") Duration refreshTokenTtl) {
        this.refreshTokenTtl = refreshTokenTtl;
    }

    public synchronized RefreshSession create(String username) {

        clearSession();

        String refreshToken = generateToken();

        this.sessionId = UUID.randomUUID().toString();
        this.username = username;
        this.currentTokenHash = hash(refreshToken);
        this.expiresAt = Instant.now().plus(refreshTokenTtl);

        return new RefreshSession(
                sessionId,
                username,
                refreshToken
        );
    }

    public synchronized RefreshSession rotate(String refreshToken) {
        validate(refreshToken);

        if (usedTokenHashes.size() >= MAX_ROTATIONS) {
            clearSession();
            throw unauthorized();
        }

        usedTokenHashes.add(currentTokenHash);

        String newRefreshToken = generateToken();

        currentTokenHash = hash(newRefreshToken);

        return new RefreshSession(
                sessionId,
                username,
                newRefreshToken
        );
    }

    public synchronized void revoke(String refreshToken) {
        validate(refreshToken);

        clearSession();
    }

    public synchronized boolean isActive(String sessionId) {
        if (this.sessionId == null || sessionId == null) {
            return false;
        }

        if (!Instant.now().isBefore(expiresAt)) {
            clearSession();
            return false;
        }

        return this.sessionId.equals(sessionId);
    }

    private void validate(String refreshToken) {
        if (refreshToken == null
                || refreshToken.isBlank()
                || currentTokenHash == null) {

            throw unauthorized();
        }

        if (!Instant.now().isBefore(expiresAt)) {
            clearSession();
            throw unauthorized();
        }

        String receivedHash = hash(refreshToken);

        if (usedTokenHashes.contains(receivedHash)) {
            clearSession();
            throw unauthorized();
        }

        if (!currentTokenHash.equals(receivedHash)) {
            throw unauthorized();
        }
    }

    private String generateToken() {
        byte[] bytes = new byte[TOKEN_SIZE];

        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    private String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] result = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(result);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private void clearSession() {
        sessionId = null;
        username = null;
        currentTokenHash = null;
        expiresAt = null;

        usedTokenHashes.clear();
    }

    private ResponseStatusException unauthorized() {
        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Недействительный или просроченный Refresh Token"
        );
    }

    public record RefreshSession(
            String sessionId,
            String username,
            String refreshToken
    ) {
    }
}