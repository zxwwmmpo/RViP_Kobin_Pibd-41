package com.example.storage.service;

import com.example.storage.dto.FileUploadResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.nio.file.StandardCopyOption;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Locale;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Slf4j
@Service
public class FileStorageService {

    private final Path directory;
    private final DiscoveryClient discoveryClient;
    private final String instanceId;
    private final RestClient replicaClient;

    public FileStorageService(
            @Value("${storage.directory}") String directory,
            @Value("${eureka.instance.instance-id}") String instanceId,
            DiscoveryClient discoveryClient
    ) throws IOException {
        this.directory = Path.of(directory).toAbsolutePath().normalize();
        Files.createDirectories(this.directory);
        this.instanceId = instanceId;
        this.discoveryClient = discoveryClient;

        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(10000);
        this.replicaClient = RestClient.builder().requestFactory(factory).build();
    }

    public FileUploadResponse save(MultipartFile file) {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "файл пустой");
        }

        String originalName = file.getOriginalFilename();

        if (originalName == null || !originalName.toLowerCase(Locale.ROOT).endsWith(".csv")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ожидается файл с расширением .csv");
        }

        try {
            return saveReport(UUID.randomUUID(), file.getBytes());
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "не удалось сохранить файл", exception);
        }

    }

    public Resource load(UUID id) {
        Path file = directory.resolve(id + ".csv");

        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "файл не найден");
        }

        log.info("выдача CSV: id={}", id);
        return new FileSystemResource(file);
    }


    public FileUploadResponse saveReport(UUID id, byte[] content) throws IOException {
        FileUploadResponse response = saveLocal(id, content);

        var replica = discoveryClient.getInstances("vetclinic-storage").stream()
                .filter(instance -> !instanceId.equals(instance.getInstanceId()))
                .findFirst();

        if (replica.isEmpty()) {
            log.info("CSV сохранён локально, второй storage не найден: reportId={}", id);
            return response;
        }

        try {
            replicaClient.put()
                    .uri(replica.get().getUri().resolve("/api/files/" + id))
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(content)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, "не удалось записать вторую копию", exception);
        }

        return response;
    }


    public synchronized FileUploadResponse saveLocal(UUID reportId, byte[] content) throws IOException {
        if (reportId == null || content == null || content.length == 0) {
            throw new IllegalArgumentException("отсутствует идентификатор или содержимое отчета");
        }
        if (content.length > 20 * 1024 * 1024) {
            throw new IllegalArgumentException("размер CSV превышает 20 МБ");
        }

        String fileName = reportId + ".csv";
        Path destination = directory.resolve(fileName);

        if (Files.isRegularFile(destination, LinkOption.NOFOLLOW_LINKS)) {
            log.info("отчет уже сохранен: reportId={}", reportId);
            return new FileUploadResponse(reportId.toString(), fileName, Files.size(destination));
        }

        Path temporary = Files.createTempFile(directory, reportId + "-", ".tmp");

        try {
            Files.write(temporary, content);
            Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE);
            log.info("отчет сохранен: reportId={}, size={}", reportId, content.length);
            return new FileUploadResponse(reportId.toString(), fileName, content.length);
        } finally {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException exception) {
                log.warn("не удалось удалить временный файл: {}", temporary, exception);
            }
        }
    }
}