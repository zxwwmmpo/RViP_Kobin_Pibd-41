package com.example.storage.dto;

import java.util.UUID;

public record QualificationStatusResponse(UUID documentId, String status) {
}