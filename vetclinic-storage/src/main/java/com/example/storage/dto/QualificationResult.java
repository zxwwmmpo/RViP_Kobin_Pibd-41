package com.example.storage.dto;

import java.util.UUID;

public record QualificationResult(UUID documentId, boolean success, String reason) {
}