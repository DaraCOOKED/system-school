package com.pse.sob.materialrequest.notification;

import java.util.Map;
import java.util.UUID;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
public class TeacherWelcomeEmail {
    private final EmailSettings settings;
    private final ResendEmailClient resend;
    private final GmailSmtpClient smtp;
    private final ObjectMapper json;
    private final Environment environment;

    TeacherWelcomeEmail(EmailSettings settings, ResendEmailClient resend, GmailSmtpClient smtp,
                        ObjectMapper json, Environment environment) {
        this.settings = settings;
        this.resend = resend;
        this.smtp = smtp;
        this.json = json;
        this.environment = environment;
    }

    public boolean available() {
        return environment.acceptsProfiles(Profiles.of("prod")) && !settings.testMode
                && (settings.mode.equals("RESEND") || settings.mode.equals("SMTP"));
    }

    public void send(String email, String temporaryPassword) {
        if (!available()) throw new IllegalStateException("Direct account email is unavailable.");
        String body = "Your School of Business teacher account is ready.\n\nTemporary password: "
                + temporaryPassword + "\n\nSign in and change your password in My Account.";
        String payload = json.writeValueAsString(Map.of(
                "from", settings.mode.equals("SMTP") ? settings.smtpUser : settings.from,
                "to", new String[] { email },
                "subject", "School of Business teacher account",
                "text", body,
                "html", "<p>Your School of Business teacher account is ready.</p><p>Temporary password: <strong>"
                        + temporaryPassword + "</strong></p><p>Sign in and change your password in My Account.</p>"));
        if (settings.mode.equals("SMTP")) smtp.send(payload);
        else resend.send(payload, UUID.randomUUID().toString());
    }
}
