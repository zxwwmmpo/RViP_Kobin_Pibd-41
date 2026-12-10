package com.example.report.outbox;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class OutboxRepository {

    private final JdbcClient jdbc;

    public void insert(UUID reportId, byte[] payload) {
        jdbc.sql("""
                INSERT INTO outbox_message (report_id, payload)
                VALUES (:reportId, :payload)
                """)
                .param("reportId", reportId)
                .param("payload", payload)
                .update();
    }

    public Optional<PendingReport> lockNextPending() {
        return jdbc.sql("""
                SELECT report_id, payload
                FROM outbox_message
                WHERE sent_at IS NULL
                  AND next_attempt_at <= CURRENT_TIMESTAMP
                ORDER BY next_attempt_at, report_id
                LIMIT 1
                FOR UPDATE SKIP LOCKED
                """)
                .query((rs, rowNum) -> new PendingReport(
                        rs.getObject("report_id", UUID.class),
                        rs.getBytes("payload")))
                .optional();
    }

    public void markSent(UUID reportId) {
        jdbc.sql("""
                UPDATE outbox_message
                SET sent_at = clock_timestamp()
                WHERE report_id = :reportId
                """)
                .param("reportId", reportId)
                .update();
    }

    public void scheduleRetry(UUID reportId) {
        jdbc.sql("""
                UPDATE outbox_message
                SET next_attempt_at = clock_timestamp() + INTERVAL '5 seconds'
                WHERE report_id = :reportId
                """)
                .param("reportId", reportId)
                .update();
    }

    public record PendingReport(UUID reportId, byte[] payload) {
    }
}