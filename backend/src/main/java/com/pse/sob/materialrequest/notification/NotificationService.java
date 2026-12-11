package com.pse.sob.materialrequest.notification;

import java.util.List;
import java.util.Map;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.http.HttpStatus;
import com.pse.sob.materialrequest.common.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private final JdbcTemplate jdbc;
    private final String mode;

    NotificationService(JdbcTemplate jdbc, @Value("${MAIL_MODE:LOG}") String mode) {
        this.jdbc = jdbc;
        this.mode = mode;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void process(long requestId) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT n.id, n.status, n.recipient_email, r.status AS decision,
                       r.rejection_reason, r.pickup_at, u.full_name
                FROM email_notifications n
                JOIN material_requests r ON r.id = n.request_id
                JOIN users u ON u.id = r.requester_id
                WHERE n.request_id = ? FOR UPDATE
                """, requestId);
        if (rows.isEmpty() || "SENT".equals(rows.getFirst().get("status"))) return;
        var notice = rows.getFirst();
        long id = ((Number) notice.get("id")).longValue();
        if (!mode.equals("LOG")) {
            jdbc.update("""
                    UPDATE email_notifications SET status = 'FAILED', attempt_count = attempt_count + 1,
                        last_error = 'SMTP mode is not configured in this build' WHERE id = ?
                    """, id);
            return;
        }
        var items = jdbc.queryForList("""
                SELECT material_name, unit, quantity FROM material_request_items
                WHERE request_id = ? ORDER BY material_id
                """, requestId);
        String pickup = notice.get("pickup_at") instanceof java.sql.Timestamp time
                ? time.toInstant().atZone(java.time.ZoneId.of("Asia/Phnom_Penh"))
                        .format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy 'at' h:mm a"))
                : null;
        log.info("LOG mail to {}: material request {} was {}. Requester: {}. Pickup: {} (Asia/Phnom_Penh). Items: {}. Reason: {}",
                notice.get("recipient_email"), requestId, notice.get("decision"),
                notice.get("full_name"), pickup, items, notice.get("rejection_reason"));
        jdbc.update("""
                UPDATE email_notifications SET status = 'SENT', attempt_count = attempt_count + 1,
                    last_error = NULL, sent_at = UTC_TIMESTAMP(6) WHERE id = ?
                """, id);
    }

    @Transactional
    void resend(long requestId) {
        var rows = jdbc.queryForList("""
                SELECT id, status, created_at FROM email_notifications
                WHERE request_id = ? FOR UPDATE
                """, requestId);
        if (rows.isEmpty()) throw new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Notification not found.");
        var notice = rows.getFirst();
        String status = (String) notice.get("status");
        Instant created = ((java.sql.Timestamp) notice.get("created_at")).toInstant();
        if (!"FAILED".equals(status) && !("PENDING".equals(status)
                && created.isBefore(Instant.now().minus(2, ChronoUnit.MINUTES)))) {
            throw new BusinessException(HttpStatus.CONFLICT, "EMAIL_NOT_READY", "Notification cannot be resent yet.");
        }
        process(requestId);
    }
}
