package com.pse.sob.materialrequest.notification;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

@Component
public class EmailSettings {
    final String mode;
    final String apiKey;
    final String from;
    final String testRecipient;
    final boolean testMode;
    final String smtpUser;
    final String smtpFromName;

    public EmailSettings(@Value("${EMAIL_MODE:}") String emailMode,
            @Value("${MAIL_MODE:}") String legacyMode,
            @Value("${RESEND_API_KEY:}") String apiKey,
            @Value("${RESEND_FROM_EMAIL:SoB Administration <onboarding@resend.dev>}") String from,
            @Value("${RESEND_TEST_EMAIL:}") String testRecipient,
            @Value("${EMAIL_TEST_MODE:true}") boolean testMode,
            @Value("${MAIL_USERNAME:}") String smtpUser,
            @Value("${MAIL_PASSWORD:}") String smtpPassword,
            @Value("${SMTP_TEST_EMAIL:}") String smtpTestRecipient,
            @Value("${MAIL_FROM_NAME:}") String smtpFromName,
            @Value("${MAIL_FROM_ADDRESS:}") String smtpFromAddress,
            Environment environment) {
        this.mode = resolveMode(emailMode, legacyMode, apiKey);
        this.apiKey = apiKey;
        this.testMode = testMode;
        this.smtpUser = smtpUser;
        this.smtpFromName = smtpFromName;
        this.from = this.mode.equals("SMTP") ? smtpFromAddress : testMode ? "SoB Administration <onboarding@resend.dev>" : from;
        this.testRecipient = this.mode.equals("SMTP") ? smtpTestRecipient : testRecipient;
        if (!this.mode.equals("LOG") && !this.mode.equals("RESEND") && !this.mode.equals("SMTP")) {
            throw new IllegalStateException("EMAIL_MODE must be LOG, RESEND or SMTP.");
        }
        if (this.mode.equals("RESEND")) {
            if (apiKey.isBlank() || (testMode && !validEmail(testRecipient))) {
                throw new IllegalStateException("Resend requires an API key and a valid test recipient in test mode.");
            }
            if (!testMode && (!environment.acceptsProfiles(Profiles.of("prod"))
                    || from.isBlank() || from.contains("resend.dev"))) {
                throw new IllegalStateException("Live recipients require prod profile and an official verified sender.");
            }
        }
        if (this.mode.equals("SMTP")) {
            if (!smtpUser.equalsIgnoreCase("dara.somnang.dev@gmail.com") || smtpPassword.isBlank()
                    || !smtpFromAddress.equalsIgnoreCase(smtpUser)
                    || !smtpFromName.equals("SoB Administration")) {
                throw new IllegalStateException("SMTP requires the Gmail sender, App Password, and SoB Administration from address/name.");
            }
            if (testMode && !validEmail(smtpTestRecipient)) {
                throw new IllegalStateException("SMTP test mode requires a valid SMTP_TEST_EMAIL.");
            }
        }
    }

    static String resolveMode(String emailMode, String legacyMode, String apiKey) {
        String selected = !emailMode.isBlank() ? emailMode : legacyMode;
        if ((selected.isBlank() || selected.equalsIgnoreCase("LOG")) && !apiKey.isBlank()) {
            throw new IllegalStateException("RESEND_API_KEY is configured but email mode is LOG; set EMAIL_MODE=RESEND.");
        }
        if (!emailMode.isBlank() && !legacyMode.isBlank()
                && !emailMode.equalsIgnoreCase(legacyMode) && !legacyMode.equalsIgnoreCase("LOG")) {
            throw new IllegalStateException("EMAIL_MODE and MAIL_MODE conflict; remove the obsolete MAIL_MODE setting.");
        }
        return (selected.isBlank() ? "LOG" : selected).trim().toUpperCase(java.util.Locale.ROOT);
    }

    private static boolean validEmail(String value) {
        return value.matches("[^\\s<>@,;]+@[^\\s<>@,;]+\\.[^\\s<>@,;]+");
    }

    Map<String, Object> publicInfo() {
        return Map.of("mode", mode, "testMode", testMode,
                "testRecipient", testMode ? testRecipient : "");
    }
}
