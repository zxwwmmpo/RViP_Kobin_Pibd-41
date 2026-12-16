package com.example.demo.listener;

import com.example.demo.config.QualificationRabbitConfig;
import com.example.demo.dto.QualificationDocumentUploaded;
import com.example.demo.dto.QualificationResult;
import com.example.demo.service.QualificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class QualificationMessageListener {

    private final QualificationService qualificationService;
    private final RabbitTemplate rabbitTemplate;

    @RabbitListener(queues = QualificationRabbitConfig.UPLOADED_QUEUE)
    public void handle(QualificationDocumentUploaded event) {

        log.info("Получено событие загрузки документа: documentId={}", event.documentId());

        QualificationResult result = qualificationService.process(event);

        rabbitTemplate.convertAndSend(QualificationRabbitConfig.EXCHANGE, QualificationRabbitConfig.RESULT_QUEUE, result);

        log.info("Отправлен результат обработки документа: documentId={}, success={}", result.documentId(), result.success());
    }
}