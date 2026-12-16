package com.example.storage.service;

import com.example.storage.config.QualificationRabbitConfig;
import com.example.storage.dto.QualificationDocumentUploaded;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class QualificationPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publish(QualificationStorageService.QualificationDocument document) {

        var event = new QualificationDocumentUploaded(document.documentId(), document.employees());

        rabbitTemplate.convertAndSend(QualificationRabbitConfig.EXCHANGE, QualificationRabbitConfig.UPLOADED_QUEUE, event);

        log.info("Отправлено событие загрузки документа: documentId={}", document.documentId());
    }
}