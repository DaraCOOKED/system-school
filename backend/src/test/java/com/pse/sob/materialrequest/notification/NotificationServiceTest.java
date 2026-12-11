package com.pse.sob.materialrequest.notification;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import static org.mockito.Mockito.*;

class NotificationServiceTest {
    @Test
    void smtpFailureMarksOnlyTheNotificationFailed() {
        var jdbc = mock(JdbcTemplate.class);
        var sender = mock(JavaMailSender.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(sender);
        when(jdbc.queryForList(anyString(), eq(7L), eq("DELAYED"))).thenReturn(List.of(Map.of(
                "id", 3L, "status", "PENDING", "notification_type", "DELAYED",
                "recipient_email", "teacher@example.test", "full_name", "Teacher One",
                "delay_reason", "Waiting for delivery",
                "expected_availability", Date.valueOf(LocalDate.of(2027, 1, 10)))));
        when(jdbc.queryForList(anyString(), eq(7L))).thenReturn(List.of(Map.of(
                "material_name", "Pens", "unit", "piece", "quantity", 15)));
        doThrow(new MailSendException("SMTP unavailable")).when(sender).send(any(SimpleMailMessage.class));

        new NotificationService(jdbc, "SMTP", "sob@example.test", provider).process(7, "DELAYED");

        verify(jdbc).update(contains("status = 'FAILED'"), anyString(), eq(3L));
    }
}
