package com.example.storage.dto;

import java.util.List;
import java.util.UUID;

public record QualificationDocumentUploaded(UUID documentId, List<QualificationRow> employees) {
}