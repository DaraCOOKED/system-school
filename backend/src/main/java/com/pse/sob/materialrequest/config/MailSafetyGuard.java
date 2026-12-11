package com.pse.sob.materialrequest.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

@Component
class MailSafetyGuard implements ApplicationRunner {
    private final Environment environment;
    private final String mode;
    private final String host;
    private final String from;
    private final String password;

    MailSafetyGuard(Environment environment,
                    @Value("${MAIL_MODE:LOG}") String mode,
                    @Value("${MAIL_HOST:}") String host,
                    @Value("${MAIL_FROM_ADDRESS:}") String from,
                    @Value("${MAIL_PASSWORD:}") String password) {
        this.environment = environment;
        this.mode = mode;
        this.host = host;
        this.from = from;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        boolean production = environment.acceptsProfiles(Profiles.of("prod"));
        if (!production && "smtp.resend.com".equalsIgnoreCase(host.strip())) {
            throw new IllegalStateException("Resend SMTP is disabled outside the prod profile.");
        }
        if (production && "SMTP".equalsIgnoreCase(mode)
                && (from.isBlank() || password.isBlank())) {
            throw new IllegalStateException("Production SMTP requires sender address and password.");
        }
        if (!"LOG".equalsIgnoreCase(mode) && !"SMTP".equalsIgnoreCase(mode)) {
            throw new IllegalStateException("MAIL_MODE must be LOG or SMTP.");
        }
    }
}
