package com.pse.sob.materialrequest.notification;

import com.pse.sob.materialrequest.common.BusinessException;
import com.pse.sob.materialrequest.service.ServiceDecisionEvent;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.util.HtmlUtils;
import tools.jackson.databind.ObjectMapper;

@Component
public class ServiceRequestNotificationService {
    private final JdbcTemplate jdbc;
    private final EmailSettings settings;
    private final GmailSmtpClient smtp;
    private final ResendEmailClient resend;
    private final ObjectMapper json;
    private final TransactionTemplate transaction;

    ServiceRequestNotificationService(JdbcTemplate jdbc, EmailSettings settings, GmailSmtpClient smtp,
            ResendEmailClient resend, ObjectMapper json, PlatformTransactionManager manager) {
        this.jdbc = jdbc; this.settings = settings; this.smtp = smtp; this.resend = resend; this.json = json;
        transaction = new TransactionTemplate(manager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void afterCommit(ServiceDecisionEvent event) { process(event.requestId()); }

    @PreAuthorize("hasRole('ADMIN')")
    public void retry(String code, long requestId, long notificationId) {
        var exists = jdbc.queryForList("""
            SELECT n.id FROM service_request_notifications n JOIN service_requests r ON r.id = n.request_id
            WHERE n.id = ? AND n.request_id = ? AND r.service_code = ?
            """, notificationId, requestId, code);
        if (exists.isEmpty()) throw new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Notification not found.");
        process(requestId);
    }

    public void process(long requestId) {
        var claim = transaction.execute(ignored -> claim(requestId));
        if (claim == null) return;
        try {
            var payload = json.readTree(claim.payload());
            String destination = payload.path("to").get(0).asText();
            if (!destination.equals(settings.testMode ? settings.testRecipient : claim.recipient())
                    || !payload.path("from").asText().equals(settings.from))
                throw new IllegalStateException("Stored notification routing does not match the current configuration.");
            String providerId = settings.mode.equals("SMTP") ? smtp.send(claim.payload())
                    : resend.send(claim.payload(), claim.key());
            transaction.executeWithoutResult(ignored -> jdbc.update("""
                UPDATE service_request_notifications SET status = 'SENT', provider_message_id = ?,
                    last_error = NULL, sent_at = UTC_TIMESTAMP(6)
                WHERE id = ? AND status = 'SENDING'
                """, providerId, claim.id()));
        } catch (RuntimeException failure) {
            transaction.executeWithoutResult(ignored -> jdbc.update("""
                UPDATE service_request_notifications SET status = 'FAILED', last_error = ?
                WHERE id = ? AND status = 'SENDING'
                """, NotificationService.safeError(failure), claim.id()));
        }
    }

    private Claim claim(long requestId) {
        var rows = jdbc.queryForList("""
            SELECT n.*, r.service_code, r.requester_name, r.summary, r.status AS decision,
                   r.decision_reason, r.answers FROM service_request_notifications n
            JOIN service_requests r ON r.id = n.request_id WHERE n.request_id = ? FOR UPDATE
            """, requestId);
        if (rows.isEmpty() || settings.mode.equals("LOG")) return null;
        var notice = rows.getFirst();
        long id = ((Number) notice.get("id")).longValue();
        if ("SENT".equals(notice.get("status"))) return null;
        if ("SENDING".equals(notice.get("status")) && ((Timestamp) notice.get("updated_at")).toInstant()
                .isAfter(Instant.now().minus(2, ChronoUnit.MINUTES))) return null;
        if (notice.get("first_attempt_at") instanceof Timestamp first
                && first.toInstant().isBefore(Instant.now().minus(23, ChronoUnit.HOURS))) {
            jdbc.update("UPDATE service_request_notifications SET status = 'FAILED', last_error = ? WHERE id = ?",
                    "Retry window expired. Check whether this email was already accepted before sending again.", id);
            return null;
        }
        String payload = (String) notice.get("provider_payload");
        if (payload == null) payload = payload(requestId, notice);
        jdbc.update("""
            UPDATE service_request_notifications SET status = 'SENDING', provider_payload = ?,
                attempt_count = attempt_count + 1, first_attempt_at = COALESCE(first_attempt_at, UTC_TIMESTAMP(6)),
                last_error = NULL WHERE id = ?
            """, payload, id);
        return new Claim(id, (String) notice.get("idempotency_key"), payload, (String) notice.get("recipient_email"));
    }

    private String payload(long requestId, Map<String, Object> notice) {
        String service = switch ((String) notice.get("service_code")) {
            case "event-support" -> "Event Support";
            case "archived-files" -> "Archived File";
            case "copying" -> "Copying";
            default -> throw new IllegalStateException("Unknown service code.");
        };
        String decision = (String) notice.get("decision");
        String subject = service + " Request " + (decision.equals("APPROVED") ? "Approved" : "Rejected");
        String reference = com.pse.sob.materialrequest.service.ServiceRequestService.reference((String) notice.get("service_code"), requestId);
        String reason = notice.get("decision_reason") == null ? "" : (String) notice.get("decision_reason");
        String scheduledDate = "";
        if ("event-support".equals(notice.get("service_code"))) {
            var answers = json.readTree((String) notice.get("answers"));
            scheduledDate = answers.path("eventDate").asText("");
        }
        String text = "Dear " + notice.get("requester_name") + ",\n\nYour " + service + " request (" + reference + ") has been "
                + decision.toLowerCase(java.util.Locale.ROOT) + ".\n"
                + (scheduledDate.isBlank() ? "" : "Event date: " + scheduledDate + "\n")
                + (reason.isBlank() ? "" : "Response: " + reason + "\n")
                + "\nSchool of Business Administration";
        String logo = settings.mode.equals("SMTP")
                ? "<img src=\"cid:pse-logo\" alt=\"PSE Institute\" width=\"120\" style=\"display:block\">"
                : "<strong>PSE Institute</strong>";
        String html = "<div style=\"font-family:Arial,sans-serif;max-width:600px;margin:auto;color:#122f43\">"
                + "<div style=\"background:#024a6c;color:white;padding:20px\">" + logo + "<h2 style=\"margin-bottom:0\">"
                + HtmlUtils.htmlEscape(subject) + "</h2></div><div style=\"padding:22px\"><p>Dear "
                + HtmlUtils.htmlEscape((String) notice.get("requester_name")) + ",</p><p>Your "
                + HtmlUtils.htmlEscape(service) + " request <strong>" + HtmlUtils.htmlEscape(reference)
                + "</strong> has been <strong>" + HtmlUtils.htmlEscape(decision.toLowerCase(java.util.Locale.ROOT))
                + "</strong>.</p><p>" + HtmlUtils.htmlEscape((String) notice.get("summary")) + "</p>"
                + (scheduledDate.isBlank() ? "" : "<p><strong>Event date:</strong> " + HtmlUtils.htmlEscape(scheduledDate) + "</p>")
                + (reason.isBlank() ? "" : "<p><strong>Response:</strong> " + HtmlUtils.htmlEscape(reason) + "</p>")
                + "<p>School of Business Administration</p></div></div>";
        return json.writeValueAsString(Map.of("from", settings.from,
                "to", List.of(settings.testMode ? settings.testRecipient : (String) notice.get("recipient_email")),
                "subject", (settings.testMode ? "[TEST] " : "") + subject, "html", html, "text", text));
    }

    private record Claim(long id, String key, String payload, String recipient) {}
}
