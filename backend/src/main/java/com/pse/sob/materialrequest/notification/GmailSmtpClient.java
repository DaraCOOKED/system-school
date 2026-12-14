package com.pse.sob.materialrequest.notification;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
class GmailSmtpClient {
    private final JavaMailSender mail;
    private final ObjectMapper json;
    private final EmailSettings settings;
    private static final String LOGO_CID = "pse-logo";

    GmailSmtpClient(JavaMailSender mail, ObjectMapper json, EmailSettings settings) {
        this.mail = mail;
        this.json = json;
        this.settings = settings;
    }

    String send(String payload) {
        var data = json.readTree(payload);
        try {
            var message = mail.createMimeMessage();
            var helper = new MimeMessageHelper(message, MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED, "UTF-8");
            helper.setFrom(new InternetAddress(data.path("from").asText(), settings.smtpFromName, "UTF-8"));
            helper.setTo(data.path("to").get(0).asText());
            helper.setSubject(data.path("subject").asText());
            helper.setText(data.path("text").asText(), data.path("html").asText());
            helper.addInline(LOGO_CID, new ClassPathResource("mail/pse-logo.png"), "image/png");
            mail.send(message);
            return message.getMessageID() == null ? "SMTP accepted" : message.getMessageID();
        } catch (MessagingException | java.io.UnsupportedEncodingException e) {
            throw new IllegalStateException("Could not prepare SMTP email", e);
        }
    }
}
