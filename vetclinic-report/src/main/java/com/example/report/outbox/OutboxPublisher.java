package com.example.report.outbox;

import com.example.report.service.ReportMessagePublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
@RequiredArgsConstructor
public class OutboxPublisher {

    private final OutboxRepository outbox;
    private final ReportMessagePublisher publisher;
    private final TransactionTemplate transaction;

    @Scheduled(fixedDelay = 1000)
    public void publishNext() {
        transaction.executeWithoutResult(status ->
                outbox.lockNextPending().ifPresent(this::publish));
    }

    private void publish(OutboxRepository.PendingReport report) {
        if (publisher.publish(report.reportId(), report.payload())) {
            outbox.markSent(report.reportId());
        } else {
            outbox.scheduleRetry(report.reportId());
        }
    }
}