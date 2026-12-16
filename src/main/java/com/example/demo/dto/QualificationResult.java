package com.example.demo.dto;

import java.util.UUID;

public record QualificationResult(UUID documentId, boolean success, String reason) {
}