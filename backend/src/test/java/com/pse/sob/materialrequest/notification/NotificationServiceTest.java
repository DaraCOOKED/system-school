package com.pse.sob.materialrequest.notification;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import tools.jackson.databind.json.JsonMapper;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

class NotificationServiceTest {
    final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    final ResendEmailClient sender = mock(ResendEmailClient.class);
    final GmailSmtpClient smtp = mock(GmailSmtpClient.class);
    final EmailSettings settings = new EmailSettings("RESEND", "", "fake-test-key", "ignored@example.test",
            "demo@example.test", true, "", "", "", "SoB Administration", "dara.somnang.dev@gmail.com", mock(Environment.class));
    final NotificationService service = new NotificationService(jdbc, settings, sender, smtp,
            JsonMapper.builder().build(), mock(PlatformTransactionManager.class));

    Map<String, Object> notice(String status) {
        var n = new HashMap<String, Object>();
        n.putAll(Map.of("id", 3L, "status", status, "notification_type", "DELAYED",
                "recipient_email", "teacher@example.test", "full_name", "Teacher មួយ",
                "delay_reason", "Waiting for delivery", "expected_availability", Date.valueOf(LocalDate.of(2027, 1, 10)),
                "idempotency_key", "stable-uuid", "updated_at", Timestamp.from(Instant.now())));
        return n;
    }

    void setup(Map<String, Object> notice) {
        when(jdbc.queryForList(anyString(), eq(7L), eq("DELAYED"))).thenReturn(List.of(notice));
        when(jdbc.queryForList(anyString(), eq(7L))).thenReturn(List.of(Map.of(
                "material_name", "Pens", "unit", "piece", "quantity", 15)));
    }

    @Test void testModeRedirectsAndStoresProviderIdAfterClaimCommits() {
        setup(notice("PENDING"));
        when(sender.send(anyString(), eq("stable-uuid"))).thenReturn("provider-123");
        service.process(7, "DELAYED");
        var payload = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(sender).send(payload.capture(), eq("stable-uuid"));
        var json = JsonMapper.builder().build().readTree(payload.getValue());
        assertThat(json.path("to").get(0).asText()).isEqualTo("demo@example.test");
        assertThat(json.path("from").asText()).isEqualTo("SoB Administration <onboarding@resend.dev>");
        assertThat(json.path("subject").asText()).startsWith("[TEST] Material Request Delayed");
        assertThat(json.path("text").asText()).contains("Waiting for delivery", "15 piece");
        verify(jdbc).update(contains("provider_message_id = ?"), eq("provider-123"), eq(3L));
    }

    @Test void failureChangesOnlyNotificationAndRetryReusesIdenticalPayload() {
        var n = notice("FAILED");
        String payload = "{\"from\":\"SoB Administration <onboarding@resend.dev>\",\"to\":[\"demo@example.test\"],\"subject\":\"[TEST] Saved payload\"}";
        n.put("provider_payload", payload); setup(n);
        when(sender.send(anyString(), anyString())).thenThrow(new IllegalStateException("secret provider response"));
        service.process(7, "DELAYED");
        verify(sender).send(payload, "stable-uuid");
        verify(jdbc).update(contains("status = 'FAILED'"), argThat((String s) -> !s.contains("secret")), eq(3L));
        verify(jdbc, never()).update(contains("stock_quantity"), any(Object[].class));
    }

    @Test void sentAndInFlightNotificationsCannotSendAgain() {
        setup(notice("SENT")); service.process(7, "DELAYED");
        setup(notice("SENDING")); service.process(7, "DELAYED");
        verifyNoInteractions(sender);
    }

    @Test void expiredIdempotencyWindowBlocksDuplicateRisk() {
        var n = notice("FAILED"); n.put("first_attempt_at", Timestamp.from(Instant.now().minusSeconds(24 * 3600)));
        setup(n); service.process(7, "DELAYED"); verifyNoInteractions(sender);
        verify(jdbc).update(contains("status = 'FAILED'"), contains("Retry window expired"), eq(3L));
    }

    @Test void changedTestRecipientNeverSendsFrozenMailToSchoolStaff() {
        var n = notice("FAILED");
        n.put("provider_payload", "{\"to\":[\"staff@school.test\"],\"from\":\"School\",\"subject\":\"Live\"}");
        setup(n); service.process(7, "DELAYED"); verifyNoInteractions(sender);
    }

    @Test void smtpUsesTeacherTestRecipientAndDoesNotCallResend() {
        var smtpSettings = new EmailSettings("SMTP", "", "", "", "", true,
                "dara.somnang.dev@gmail.com", "app-password", "teacher-test@example.test", "SoB Administration", "dara.somnang.dev@gmail.com", mock(Environment.class));
        var smtpService = new NotificationService(jdbc, smtpSettings, sender, smtp,
                JsonMapper.builder().build(), mock(PlatformTransactionManager.class));
        setup(notice("PENDING"));
        when(smtp.send(anyString())).thenReturn("smtp-id");
        smtpService.process(7, "DELAYED");
        var payload = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(smtp).send(payload.capture());
        var data = JsonMapper.builder().build().readTree(payload.getValue());
        assertThat(data.path("to").get(0).asText()).isEqualTo("teacher-test@example.test");
        assertThat(data.path("from").asText()).isEqualTo("dara.somnang.dev@gmail.com");
        assertThat(data.path("text").asText()).contains("Waiting for delivery", "10 January 2027");
        verifyNoInteractions(sender);
    }

    @Test void directSmtpUsesRequestEmailSnapshot() {
        var env = mock(Environment.class);
        var live = new EmailSettings("SMTP", "", "", "", "", false,
                "dara.somnang.dev@gmail.com", "app-password", "", "SoB Administration", "dara.somnang.dev@gmail.com", env);
        var liveService = new NotificationService(jdbc, live, sender, smtp,
                JsonMapper.builder().build(), mock(PlatformTransactionManager.class));
        setup(notice("PENDING"));
        when(smtp.send(anyString())).thenReturn("smtp-id");
        liveService.process(7, "DELAYED");
        var payload = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(smtp).send(payload.capture());
        var data = JsonMapper.builder().build().readTree(payload.getValue());
        assertThat(data.path("to").get(0).asText()).isEqualTo("teacher@example.test");
        assertThat(data.path("subject").asText()).doesNotStartWith("[TEST]");
    }

    @Test void directSmtpRejectsOldTestRecipientPayload() {
        var live = new EmailSettings("SMTP", "", "", "", "", false,
                "dara.somnang.dev@gmail.com", "app-password", "", "SoB Administration", "dara.somnang.dev@gmail.com", mock(Environment.class));
        var liveService = new NotificationService(jdbc, live, sender, smtp,
                JsonMapper.builder().build(), mock(PlatformTransactionManager.class));
        var old = notice("FAILED");
        old.put("provider_payload", "{\"from\":\"dara.somnang.dev@gmail.com\",\"to\":[\"old-test@example.test\"]}");
        setup(old);
        liveService.process(7, "DELAYED");
        verifyNoInteractions(smtp, sender);
        verify(jdbc).update(contains("status = 'FAILED'"), anyString(), eq(3L));
    }

    @Test void pickupTimestampAndMySqlLocalDateTimeRepresentSameUtcInstant() {
        var expected = Instant.parse("2026-12-18T02:30:00Z");
        assertThat(NotificationService.pickupInstant(Timestamp.from(expected))).isEqualTo(expected);
        assertThat(NotificationService.pickupInstant(java.time.LocalDateTime.of(2026, 12, 18, 2, 30)))
                .isEqualTo(expected);
        assertThat(NotificationService.pickupInstant(null)).isNull();
    }
}
