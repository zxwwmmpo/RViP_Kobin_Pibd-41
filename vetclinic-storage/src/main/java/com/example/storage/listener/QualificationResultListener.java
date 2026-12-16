package com.example.storage.listener;

import com.example.storage.config.QualificationRabbitConfig;
import com.example.storage.dto.QualificationResult;
import com.example.storage.service.QualificationStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class QualificationResultListener {

    private final QualificationStorageService storageService;

    @RabbitListener(queues = QualificationRabbitConfig.RESULT_QUEUE)
    public void handle(QualificationResult result) throws IOException {

        log.info("Получен результат изменения квалификаций: documentId={}, success={}", result.documentId(), result.success());

        if (result.success()) {
            storageService.complete(result.documentId());
        } else {
            log.warn("Запуск компенсации: documentId={}, reason={}", result.documentId(), result.reason());
            storageService.compensate(result.documentId());
        }
    }
}