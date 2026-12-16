package com.example.storage.dto;

import java.util.UUID;

public record QualificationUploadResponse(UUID documentId, int employeeCount, String status) {
}