package com.pse.sob.materialrequest.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.env.Environment;
import tools.jackson.databind.json.JsonMapper;

class TeacherWelcomeEmailTest {
    final Environment environment = mock(Environment.class);
    final ResendEmailClient resend = mock(ResendEmailClient.class);
    final GmailSmtpClient smtp = mock(GmailSmtpClient.class);

    @Test void smtpTestModeSendsDirectlyToEnteredTeacherNotFixedTestRecipient() {
        var settings = new EmailSettings("SMTP", "", "", "", "", true,
                "dara.somnang.dev@gmail.com", "app-password", "fixed-test@example.test",
                "SoB Administration", "dara.somnang.dev@gmail.com", environment);
        var welcome = new TeacherWelcomeEmail(settings, resend, smtp, JsonMapper.builder().build());
        assertThat(welcome.available()).isTrue();
        welcome.send("Teacher@Example.Test", "temporary-password-123");
        var payload = ArgumentCaptor.forClass(String.class);
        verify(smtp).send(payload.capture());
        var data = JsonMapper.builder().build().readTree(payload.getValue());
        assertThat(data.path("to").get(0).asText()).isEqualTo("Teacher@Example.Test");
        assertThat(data.path("text").asText()).contains("temporary-password-123");
        verifyNoInteractions(resend);
    }

    @Test void resendProviderStillUsesEnteredAddress() {
        var settings = new EmailSettings("RESEND", "", "test-key", "", "test@example.test", true,
                "", "", "", "", "", environment);
        var welcome = new TeacherWelcomeEmail(settings, resend, smtp, JsonMapper.builder().build());
        welcome.send("teacher@example.test", "temporary-password-123");
        var payload = ArgumentCaptor.forClass(String.class);
        verify(resend).send(payload.capture(), anyString());
        assertThat(JsonMapper.builder().build().readTree(payload.getValue()).path("to").get(0).asText())
                .isEqualTo("teacher@example.test");
    }
}
