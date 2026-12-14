package com.pse.sob.materialrequest.notification;

import java.util.Properties;
import java.io.ByteArrayOutputStream;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.Environment;
import org.springframework.mail.javamail.JavaMailSender;
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class GmailSmtpClientTest {
    @Test void usesStoredRecipientAndHtmlWithoutResend() throws Exception {
        var mail = mock(JavaMailSender.class);
        var message = new MimeMessage(Session.getInstance(new Properties()));
        when(mail.createMimeMessage()).thenReturn(message);
        var settings = new EmailSettings("SMTP", "", "", "", "", false,
                "dara.somnang.dev@gmail.com", "app-password", "", "SoB Administration",
                "dara.somnang.dev@gmail.com", mock(Environment.class));
        var client = new GmailSmtpClient(mail, JsonMapper.builder().build(), settings);
        client.send("""
                {"from":"dara.somnang.dev@gmail.com","to":["teacher@example.test"],
                 "subject":"Material Request Approved","text":"Pickup tomorrow","html":"<img src='cid:pse-logo'><b>Pickup tomorrow</b>"}
                """);
        verify(mail).send(message);
        message.saveChanges();
        assertThat(message.getAllRecipients()[0].toString()).isEqualTo("teacher@example.test");
        assertThat(message.getSubject()).isEqualTo("Material Request Approved");
        assertThat(message.getContentType()).contains("multipart");
        assertThat(((InternetAddress) message.getFrom()[0]).getPersonal()).isEqualTo("SoB Administration");
        var encoded = new ByteArrayOutputStream();
        message.writeTo(encoded);
        assertThat(encoded.toString(java.nio.charset.StandardCharsets.UTF_8)).contains("Content-ID: <pse-logo>", "image/png");
    }

    @Test void smtpRequiresTestRecipientAndAppPassword() {
        var env = mock(Environment.class);
        assertThatThrownBy(() -> new EmailSettings("SMTP", "", "", "", "", true,
                "dara.somnang.dev@gmail.com", "app-password", "", "SoB Administration", "dara.somnang.dev@gmail.com", env))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new EmailSettings("SMTP", "", "", "", "", true,
                "dara.somnang.dev@gmail.com", "", "teacher@example.test", "SoB Administration", "dara.somnang.dev@gmail.com", env))
                .isInstanceOf(IllegalStateException.class);
        var valid = new EmailSettings("SMTP", "", "", "", "", true,
                "dara.somnang.dev@gmail.com", "app-password", "teacher@example.test", "SoB Administration", "dara.somnang.dev@gmail.com", env);
        assertThat(valid.mode).isEqualTo("SMTP");
        assertThat(valid.testRecipient).isEqualTo("teacher@example.test");
        var direct = new EmailSettings("SMTP", "", "", "", "", false,
                "dara.somnang.dev@gmail.com", "app-password", "", "SoB Administration", "dara.somnang.dev@gmail.com", env);
        assertThat(direct.testMode).isFalse();
    }
}
