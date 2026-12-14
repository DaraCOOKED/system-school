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

    public EmailSettings(@Value("${MAIL_MODE:LOG}") String mode,
            @Value("${RESEND_API_KEY:}") String apiKey,
            @Value("${RESEND_FROM_EMAIL:SoB Administration <onboarding@resend.dev>}") String from,
            @Value("${RESEND_TEST_EMAIL:}") String testRecipient,
            @Value("${EMAIL_TEST_MODE:true}") boolean testMode, Environment environment) {
        this.mode = mode.toUpperCase(java.util.Locale.ROOT);
        this.apiKey = apiKey;
        this.testMode = testMode;
        this.from = testMode ? "SoB Administration <onboarding@resend.dev>" : from;
        this.testRecipient = testRecipient;
        if (!this.mode.equals("LOG") && !this.mode.equals("RESEND")) {
            throw new IllegalStateException("MAIL_MODE must be LOG or RESEND.");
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
    }

    private static boolean validEmail(String value) {
        return value.matches("[^\\s<>@,;]+@[^\\s<>@,;]+\\.[^\\s<>@,;]+");
    }

    Map<String, Object> publicInfo() {
        return Map.of("mode", mode, "testMode", testMode,
                "testRecipient", testMode ? testRecipient : "");
    }
}
