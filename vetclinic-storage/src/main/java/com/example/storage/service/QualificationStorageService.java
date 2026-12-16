package com.example.storage.service;

import com.example.storage.dto.QualificationRow;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import com.example.storage.dto.QualificationRow;
import com.example.storage.dto.QualificationStatusResponse;
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Service
public class QualificationStorageService {

    private final Path pendingDirectory;
    private final Path completedDirectory;
    private final QualificationCsvService csvService;

    public QualificationStorageService(@Value("${storage.qualification-directory}") String directory, QualificationCsvService csvService) throws IOException {

        Path root = Path.of(directory).toAbsolutePath().normalize();

        this.pendingDirectory = root.resolve("pending");
        this.completedDirectory = root.resolve("completed");
        this.csvService = csvService;

        Files.createDirectories(pendingDirectory);
        Files.createDirectories(completedDirectory);
    }

    public QualificationDocument save(MultipartFile file) throws IOException {

        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Файл пустой");
        }

        String fileName = file.getOriginalFilename();

        if (fileName == null || !fileName.toLowerCase(Locale.ROOT).endsWith(".csv")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Допускаются только CSV-файлы");
        }

        byte[] content = file.getBytes();

        List<QualificationRow> employees = csvService.parse(content);

        UUID documentId = UUID.randomUUID();

        Path destination = pendingDirectory.resolve(documentId + ".csv");
        Path temporary = Files.createTempFile(pendingDirectory, documentId + "-", ".tmp");

        try {
            Files.write(temporary, content);
            Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temporary);
        }

        log.info("Документ квалификаций сохранен: documentId={}, employees={}", documentId, employees.size());

        return new QualificationDocument(documentId, employees);
    }

    public void complete(UUID documentId) throws IOException {

        Path source = pendingDirectory.resolve(documentId + ".csv");
        Path destination = completedDirectory.resolve(documentId + ".csv");

        if (Files.isRegularFile(destination)) {
            return;
        }

        try {
            Files.move(source, destination, StandardCopyOption.ATOMIC_MOVE);
        } catch (NoSuchFileException | FileAlreadyExistsException exception) {
            if (!Files.isRegularFile(destination)) {
                throw exception;
            }
        }

        log.info("Изменение квалификаций подтверждено: documentId={}", documentId);
    }

    public void compensate(UUID documentId) throws IOException {

        Path file = pendingDirectory.resolve(documentId + ".csv");

        boolean deleted = Files.deleteIfExists(file);

        if (deleted) {
            log.info("Компенсация выполнена, документ удален: documentId={}", documentId);
        } else {
            log.info("Документ отсутствует в pending: documentId={}", documentId);
        }
    }

    public QualificationStatusResponse getStatus(UUID documentId) {

        Path pending = pendingDirectory.resolve(documentId + ".csv");
        Path completed = completedDirectory.resolve(documentId + ".csv");

        if (Files.isRegularFile(pending)) {
            return new QualificationStatusResponse(documentId, "PENDING");
        }

        if (Files.isRegularFile(completed)) {
            return new QualificationStatusResponse(documentId, "COMPLETED");
        }

        if (Files.notExists(pending) && Files.notExists(completed)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Документ не найден");
        }

        throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Ошибка доступа к хранилищу");
    }

    public record QualificationDocument(UUID documentId, List<QualificationRow> employees) {
    }

}