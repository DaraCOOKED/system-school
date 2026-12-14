package com.pse.sob.materialrequest.notification;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.ObjectMapper;
import com.pse.sob.materialrequest.common.BusinessException;

@Service
class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private final JdbcTemplate jdbc;
    private final EmailSettings settings;
    private final ResendEmailClient sender;
    private final GmailSmtpClient smtp;
    private final ObjectMapper json;
    private final TransactionTemplate transaction;

    NotificationService(JdbcTemplate jdbc, EmailSettings settings, ResendEmailClient sender, GmailSmtpClient smtp,
            ObjectMapper json, PlatformTransactionManager manager) {
        this.jdbc = jdbc;
        this.settings = settings;
        this.sender = sender;
        this.smtp = smtp;
        this.json = json;
        transaction = new TransactionTemplate(manager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    // Claim and commit SENDING before contacting the provider. No inventory transaction is held open.
    public void process(long requestId, String type) {
        Claim claim = transaction.execute(ignored -> claim(requestId, type));
        if (claim == null) return;
        try {
            var payload = json.readTree(claim.payload());
            if (settings.testMode && (!payload.path("to").get(0).asText().equals(settings.testRecipient)
                    || !payload.path("from").asText().equals(settings.from)
                    || !payload.path("subject").asText().startsWith("[TEST] "))) {
                throw new IllegalStateException("Stored recipient does not match current test configuration.");
            }
            if (settings.mode.equals("SMTP") && !settings.testMode
                    && (!payload.path("to").get(0).asText().equals(claim.recipient())
                    || !payload.path("from").asText().equals(settings.from))) {
                throw new IllegalStateException("Stored SMTP payload does not match the requester and sender.");
            }
            String providerId = settings.mode.equals("SMTP") ? smtp.send(claim.payload())
                    : sender.send(claim.payload(), claim.key());
            transaction.executeWithoutResult(ignored -> jdbc.update("""
                    UPDATE email_notifications SET status = 'SENT', provider_message_id = ?,
                        last_error = NULL, sent_at = UTC_TIMESTAMP(6) WHERE id = ? AND status = 'SENDING'
                    """, providerId, claim.id()));
        } catch (RuntimeException failure) {
            // Provider response bodies can contain personal data. Never persist or log them or credentials.
            transaction.executeWithoutResult(ignored -> jdbc.update("""
                    UPDATE email_notifications SET status = 'FAILED', last_error = ? WHERE id = ? AND status = 'SENDING'
                    """, safeError(failure), claim.id()));
            log.warn("Notification {} was not confirmed ({})", claim.id(),
                    failure instanceof RestClientResponseException response ? "HTTP " + response.getStatusCode().value()
                            : failure.getClass().getSimpleName());
        }
    }

    static String safeError(RuntimeException failure) {
        if (failure instanceof org.springframework.mail.MailAuthenticationException) {
            return "Gmail rejected SMTP authentication. Check MAIL_USERNAME and the App Password.";
        }
        if (failure instanceof org.springframework.mail.MailException) {
            return "Gmail SMTP did not confirm acceptance. Check connectivity and the sender account before retrying.";
        }
        if (failure instanceof RestClientResponseException response) {
            return switch (response.getStatusCode().value()) {
                case 401 -> "Resend rejected the API key (401). Check the backend key and retry.";
                case 403 -> "Resend denied sending (403). Check the sender and permitted test recipient.";
                case 422 -> "Resend rejected the email fields (422). Check sender and test recipient.";
                case 429 -> "Resend rate limit reached (429). Retry later.";
                default -> "Resend returned HTTP " + response.getStatusCode().value() + ". Check the Resend dashboard and retry.";
            };
        }
        return "Email delivery could not be confirmed. Check backend connectivity and retry within 24 hours.";
    }

    private Claim claim(long requestId, String type) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT n.*, r.rejection_reason, r.delay_reason, r.expected_availability,
                       r.pickup_at, r.approval_instructions, u.full_name
                FROM email_notifications n JOIN material_requests r ON r.id = n.request_id
                JOIN users u ON u.id = r.requester_id
                WHERE n.request_id = ? AND n.notification_type = ? FOR UPDATE
                """, requestId, type);
        if (rows.isEmpty()) return null;
        var notice = rows.getFirst();
        long id = ((Number) notice.get("id")).longValue();
        if ("SENT".equals(notice.get("status"))) return null;
        if ("SENDING".equals(notice.get("status")) && ((Timestamp) notice.get("updated_at")).toInstant()
                .isAfter(Instant.now().minus(2, ChronoUnit.MINUTES))) return null;
        if (notice.get("first_attempt_at") instanceof Timestamp first
                && first.toInstant().isBefore(Instant.now().minus(23, ChronoUnit.HOURS))) {
            jdbc.update("UPDATE email_notifications SET status = 'FAILED', last_error = ? WHERE id = ?",
                    "Retry window expired. Check whether this email was already accepted before any further sending.", id);
            return null;
        }
        if (settings.mode.equals("LOG")) {
            log.info("Notification {} prepared in LOG mode; no email sent.", id);
            return null;
        }
        String payload = (String) notice.get("provider_payload");
        if (payload == null) {
            var items = jdbc.queryForList("""
                    SELECT material_name, unit, quantity FROM material_request_items
                    WHERE request_id = ? ORDER BY material_id
                    """, requestId).stream().map(i -> new NotificationTemplate.Item((String) i.get("material_name"),
                    (String) i.get("unit"), ((Number) i.get("quantity")).intValue())).toList();
            NotificationTemplate template;
            if (type.equals("DELAYED")) {
                var expected = notice.get("expected_availability") instanceof java.sql.Date date ? date.toLocalDate() : null;
                template = NotificationTemplate.delayed(requestId, (String) notice.get("full_name"), items,
                        (String) notice.get("delay_reason"), expected);
            } else {
                Instant pickup = pickupInstant(notice.get("pickup_at"));
                if (type.equals("APPROVED") && pickup == null) {
                    jdbc.update("UPDATE email_notifications SET status = 'FAILED', last_error = ? WHERE id = ?",
                            "Pickup date and time are missing; email was not sent.", id);
                    return null;
                }
                template = NotificationTemplate.decided(requestId, (String) notice.get("full_name"), items, type,
                        (String) notice.get("rejection_reason"), pickup, (String) notice.get("approval_instructions"));
            }
            payload = json.writeValueAsString(Map.of("from", settings.from,
                    "to", List.of(settings.testMode ? settings.testRecipient : (String) notice.get("recipient_email")),
                    "subject", (settings.testMode ? "[TEST] " : "") + template.subject(),
                    "html", settings.mode.equals("SMTP") ? template.html() : template.htmlWithoutInlineLogo(),
                    "text", template.body()));
        }
        jdbc.update("""
                UPDATE email_notifications SET status = 'SENDING', provider_payload = ?,
                    attempt_count = attempt_count + 1, first_attempt_at = COALESCE(first_attempt_at, UTC_TIMESTAMP(6)),
                    last_error = NULL WHERE id = ?
                """, payload, id);
        return new Claim(id, (String) notice.get("idempotency_key"), payload,
                (String) notice.get("recipient_email"));
    }

    static Instant pickupInstant(Object value) {
        if (value instanceof Timestamp timestamp) return timestamp.toInstant();
        if (value instanceof LocalDateTime local) return local.toInstant(java.time.ZoneOffset.UTC);
        return null;
    }

    @PreAuthorize("hasRole('ADMIN')")
    public void resend(long requestId, long notificationId) {
        var rows = jdbc.queryForList("""
                SELECT notification_type FROM email_notifications WHERE request_id = ? AND id = ?
                """, requestId, notificationId);
        if (rows.isEmpty()) throw new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Notification not found.");
        process(requestId, (String) rows.getFirst().get("notification_type"));
    }

    private record Claim(long id, String key, String payload, String recipient) {}
}
