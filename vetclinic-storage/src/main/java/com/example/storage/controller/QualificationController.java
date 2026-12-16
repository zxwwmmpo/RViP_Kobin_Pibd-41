package com.example.storage.controller;

import com.example.storage.dto.QualificationUploadResponse;
import com.example.storage.service.QualificationStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.example.storage.dto.QualificationStatusResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.UUID;
import com.example.storage.service.QualificationPublisher;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Slf4j
@RestController
@RequestMapping("/api/files/qualifications")
@RequiredArgsConstructor
public class QualificationController {

    private final QualificationStorageService storageService;
    private final QualificationPublisher publisher;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<QualificationUploadResponse> upload(@RequestPart("file") MultipartFile file) throws IOException {

        log.info("Получен документ изменения квалификаций: size={}", file.getSize());

        var document = storageService.save(file);

        publisher.publish(document);

        var response = new QualificationUploadResponse(document.documentId(), document.employees().size(), "PENDING");

        return ResponseEntity.accepted().body(response);
    }

    @GetMapping("/{documentId}")
    public ResponseEntity<QualificationStatusResponse> getStatus(@PathVariable("documentId") UUID documentId) {

        log.info("Получен запрос статуса документа: documentId={}", documentId);

        var response = storageService.getStatus(documentId);

        return ResponseEntity.ok(response);
    }
}