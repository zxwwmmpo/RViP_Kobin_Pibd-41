package com.example.demo.dto;

import java.util.List;
import java.util.UUID;

public record QualificationDocumentUploaded(UUID documentId, List<QualificationRow> employees) {
    public record QualificationRow(Long id, String qualification) {
    }
}