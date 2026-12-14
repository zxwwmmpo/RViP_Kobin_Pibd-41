package com.example.gateway.dto;

public record LoginRequest(
        String username,
        String password
) {
}