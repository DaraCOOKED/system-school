package com.pse.sob.materialrequest.notification;

import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import tools.jackson.databind.ObjectMapper;

@Service
public class TeacherWelcomeEmail {
    private static final String ACCESS_URL = "https://sob-material.public.koompi.cloud/";
    private static final String SUBJECT = "Your SoB Teacher Account Has Been Created";
    private final EmailSettings settings;
    private final ResendEmailClient resend;
    private final GmailSmtpClient smtp;
    private final ObjectMapper json;

    TeacherWelcomeEmail(EmailSettings settings, ResendEmailClient resend, GmailSmtpClient smtp,
                        ObjectMapper json) {
        this.settings = settings;
        this.resend = resend;
        this.smtp = smtp;
        this.json = json;
    }

    public boolean available() {
        return settings.mode.equals("RESEND") || settings.mode.equals("SMTP");
    }

    public void send(String name, String email, String temporaryPassword) {
        if (!available()) throw new IllegalStateException("Direct account email is unavailable.");
        String body = "Dear " + name + ",\n\n"
                + "Your SoB Request Management System account is ready.\n\n"
                + "Email: " + email + "\n"
                + "Temporary Password: " + temporaryPassword + "\n\n"
                + "Please change your password after your first login.\n\n"
                + "Access Request System:\n" + ACCESS_URL + "\n\n"
                + "Best regards,\nSoB Administration";
        String html = "<p>Dear " + HtmlUtils.htmlEscape(name) + ",</p>"
                + "<p>Your SoB Request Management System account is ready.</p>"
                + "<p>Email: " + HtmlUtils.htmlEscape(email) + "<br>Temporary Password: "
                + HtmlUtils.htmlEscape(temporaryPassword) + "</p>"
                + "<p>Please change your password after your first login.</p>"
                + "<p>Access Request System:<br><a href=\"" + ACCESS_URL + "\">" + ACCESS_URL + "</a></p>"
                + "<p>Best regards,<br>SoB Administration</p>";
        String payload = json.writeValueAsString(Map.of(
                "from", settings.mode.equals("SMTP") ? settings.smtpUser : settings.from,
                "to", new String[] { email }, "subject", SUBJECT, "text", body, "html", html));
        if (settings.mode.equals("SMTP")) smtp.send(payload);
        else resend.send(payload, UUID.randomUUID().toString());
    }
}
