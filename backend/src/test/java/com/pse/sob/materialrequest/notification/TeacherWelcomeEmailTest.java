package com.pse.sob.materialrequest.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import tools.jackson.databind.json.JsonMapper;

class TeacherWelcomeEmailTest {
    final Environment environment = mock(Environment.class);
    final ResendEmailClient resend = mock(ResendEmailClient.class);
    final GmailSmtpClient smtp = mock(GmailSmtpClient.class);

    @Test void directProviderReceivesExactTeacherAddress() {
        when(environment.acceptsProfiles(Profiles.of("prod"))).thenReturn(true);
        var settings = new EmailSettings("RESEND", "", "test-key", "SoB <teacher@school.example>", "", false,
                "", "", "", "", "", environment);
        var welcome = new TeacherWelcomeEmail(settings, resend, smtp, JsonMapper.builder().build(), environment);
        welcome.send("Teacher@Example.Test", "temporary-password-123");
        var payload = ArgumentCaptor.forClass(String.class);
        verify(resend).send(payload.capture(), anyString());
        var data = JsonMapper.builder().build().readTree(payload.getValue());
        assertThat(data.path("to").get(0).asText()).isEqualTo("Teacher@Example.Test");
        assertThat(data.path("text").asText()).contains("temporary-password-123");
        verifyNoInteractions(smtp);
    }

    @Test void testRoutingCannotReceiveCredentials() {
        var settings = new EmailSettings("RESEND", "", "test-key", "", "test@example.test", true,
                "", "", "", "", "", environment);
        var welcome = new TeacherWelcomeEmail(settings, resend, smtp, JsonMapper.builder().build(), environment);
        assertThat(welcome.available()).isFalse();
        assertThatThrownBy(() -> welcome.send("teacher@example.test", "temporary-password-123"))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(resend, smtp);
    }
}
