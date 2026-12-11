package com.pse.sob.materialrequest.notification;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.pse.sob.materialrequest.common.BusinessException;

@Service
class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private final JdbcTemplate jdbc;
    private final String mode;
    private final String from;
    private final ObjectProvider<JavaMailSender> sender;

    NotificationService(JdbcTemplate jdbc, @Value("${MAIL_MODE:LOG}") String mode,
            @Value("${MAIL_FROM_ADDRESS:}") String from, ObjectProvider<JavaMailSender> sender) {
        this.jdbc = jdbc;
        this.mode = mode;
        this.from = from;
        this.sender = sender;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void process(long requestId, String notificationType) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT n.id, n.status, n.notification_type, n.recipient_email,
                       r.rejection_reason, r.delay_reason, r.expected_availability,
                       r.pickup_at, u.full_name
                FROM email_notifications n
                JOIN material_requests r ON r.id = n.request_id
                JOIN users u ON u.id = r.requester_id
                WHERE n.request_id = ? AND n.notification_type = ? FOR UPDATE
                """, requestId, notificationType);
        if (rows.isEmpty() || "SENT".equals(rows.getFirst().get("status"))) return;
        var notice = rows.getFirst();
        long id = ((Number) notice.get("id")).longValue();
        var items = jdbc.queryForList("""
                SELECT material_name, unit, quantity FROM material_request_items
                WHERE request_id = ? ORDER BY material_id
                """, requestId).stream().map(item -> new NotificationTemplate.Item(
                (String) item.get("material_name"), (String) item.get("unit"),
                ((Number) item.get("quantity")).intValue())).toList();
        NotificationTemplate template;
        if ("DELAYED".equals(notice.get("notification_type"))) {
            var expected = notice.get("expected_availability") instanceof java.sql.Date date
                    ? date.toLocalDate() : null;
            template = NotificationTemplate.delayed(requestId, (String) notice.get("full_name"),
                    items, (String) notice.get("delay_reason"), expected);
        } else {
            String pickup = notice.get("pickup_at") instanceof java.sql.Timestamp time
                    ? time.toInstant().atZone(ZoneId.of("Asia/Phnom_Penh"))
                            .format(DateTimeFormatter.ofPattern("d MMM yyyy 'at' h:mm a")) : null;
            template = NotificationTemplate.decided(requestId, (String) notice.get("full_name"),
                    items, (String) notice.get("notification_type"),
                    (String) notice.get("rejection_reason"), pickup);
        }
        if ("LOG".equalsIgnoreCase(mode)) {
            log.info("LOG mail to {}. Subject: {}. Body: {}",
                    notice.get("recipient_email"), template.subject(), template.body());
        } else {
            try {
                JavaMailSender mailSender = sender.getIfAvailable();
                if (mailSender == null) throw new IllegalStateException("SMTP sender is unavailable");
                var message = new SimpleMailMessage();
                message.setFrom(from);
                message.setTo((String) notice.get("recipient_email"));
                message.setSubject(template.subject());
                message.setText(template.body());
                mailSender.send(message);
            } catch (MailException | IllegalStateException failure) {
                jdbc.update("""
                        UPDATE email_notifications SET status = 'FAILED', attempt_count = attempt_count + 1,
                            last_error = ? WHERE id = ?
                        """, "Delivery failed; review SMTP configuration and retry.", id);
                log.warn("Notification {} delivery failed: {}", id, failure.getClass().getSimpleName());
                return;
            }
        }
        jdbc.update("""
                UPDATE email_notifications SET status = 'SENT', attempt_count = attempt_count + 1,
                    last_error = NULL, sent_at = UTC_TIMESTAMP(6) WHERE id = ?
                """, id);
    }

    @Transactional
    void resend(long requestId) {
        var rows = jdbc.queryForList("""
                SELECT id, status, created_at, notification_type FROM email_notifications
                WHERE request_id = ? ORDER BY id DESC LIMIT 1 FOR UPDATE
                """, requestId);
        if (rows.isEmpty()) throw new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Notification not found.");
        var notice = rows.getFirst();
        String status = (String) notice.get("status");
        Instant created = ((java.sql.Timestamp) notice.get("created_at")).toInstant();
        if (!"FAILED".equals(status) && !("PENDING".equals(status)
                && created.isBefore(Instant.now().minus(2, ChronoUnit.MINUTES)))) {
            throw new BusinessException(HttpStatus.CONFLICT, "EMAIL_NOT_READY", "Notification cannot be resent yet.");
        }
        process(requestId, (String) notice.get("notification_type"));
    }
}
