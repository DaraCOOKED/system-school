package com.pse.sob.materialrequest.user;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Order(0)
class AdminBootstrap implements ApplicationRunner {

    private final BootstrapUserRepository users;
    private final PasswordEncoder encoder;
    private final String fullName;
    private final String email;
    private final String password;

    AdminBootstrap(BootstrapUserRepository users, PasswordEncoder encoder,
                   @Value("${app.bootstrap.admin-name}") String fullName,
                   @Value("${app.bootstrap.admin-email}") String email,
                   @Value("${app.bootstrap.admin-initial-password}") String password) {
        this.users = users;
        this.encoder = encoder;
        this.fullName = fullName.strip();
        this.email = email.strip().toLowerCase(Locale.ROOT);
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (users.adminExists()) {
            return;
        }
        if (fullName.isEmpty() || email.isEmpty() || password.isBlank()) {
            throw new IllegalStateException(
                    "Set ADMIN_NAME, ADMIN_EMAIL, and ADMIN_INITIAL_PASSWORD to bootstrap the administrator.");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("ADMIN_INITIAL_PASSWORD exceeds BCrypt's 72-byte limit.");
        }

        try {
            users.createAdmin(fullName, email, encoder.encode(password));
        } catch (DuplicateKeyException ex) {
            // A second application instance may have created the admin after the existence check.
            if (!users.adminExists()) {
                throw new IllegalStateException("ADMIN_EMAIL is already used by another account.");
            }
        }
    }
}
