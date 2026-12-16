package com.example.gateway;

import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.UUID;

@RestController
public class FileDownloadController {

    private final DiscoveryClient discoveryClient;
    private final RestClient storageClient;

    public FileDownloadController(DiscoveryClient discoveryClient) {
        this.discoveryClient = discoveryClient;

        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(10000);
        this.storageClient = RestClient.builder().requestFactory(factory).build();
    }

    @GetMapping("/api/files/{id:[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}}")
    public ResponseEntity<byte[]> download(@PathVariable("id") UUID id) {
        int missingCopies = 0;

        for (var instance : discoveryClient.getInstances("vetclinic-storage")) {
            try {
                return storageClient.get()
                        .uri(instance.getUri().resolve("/api/files/" + id))
                        .retrieve()
                        .toEntity(byte[].class);
            } catch (HttpClientErrorException.NotFound exception) {
                missingCopies++;
            } catch (RestClientException exception) {
                continue;
            }
        }

        HttpStatus status = missingCopies == 2
                ? HttpStatus.NOT_FOUND
                : HttpStatus.SERVICE_UNAVAILABLE;

        return ResponseEntity.status(status).build();
    }
}