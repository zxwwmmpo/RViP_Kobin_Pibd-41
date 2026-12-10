package com.example.report.service;

import com.example.report.config.RabbitConfig;
import com.example.report.dto.ReportMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReportMessagePublisher {

    private static final int MAX_MESSAGE_SIZE = 1024 * 1024;
    private final RabbitTemplate rabbitTemplate;

    public byte[] preparePayload(ReportMessage report) {
        byte[] payload = rabbitTemplate.getMessageConverter().toMessage(report, new MessageProperties()).getBody();
        if (payload.length > MAX_MESSAGE_SIZE) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "данные отчета превышают 1 МБ");
        }
        return payload;
    }

    public boolean publish(UUID reportId, byte[] payload) {
        var properties = new MessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        properties.setContentEncoding("UTF-8");
        properties.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        properties.setMessageId(reportId.toString());

        var message = new Message(payload, properties);
        var correlation = new CorrelationData();

        try {
            rabbitTemplate.send(
                    RabbitConfig.EXCHANGE,
                    RabbitConfig.ROUTING_KEY,
                    message,
                    correlation);

            var confirm = correlation.getFuture().get(10, TimeUnit.SECONDS);

            if (!confirm.ack() || correlation.getReturned() != null) {
                log.warn("RabbitMQ не подтвердил передачу отчета в очередь: reportId={}", reportId);
                return false;
            }

            return true;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            log.warn("ожидание подтверждения прервано: reportId={}", reportId);
            return false;
        } catch (AmqpException | ExecutionException | TimeoutException exception) {
            log.warn("не удалось подтвердить отправку отчета: reportId={}", reportId, exception);
            return false;
        }
    }
}