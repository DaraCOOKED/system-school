package com.pse.sob.materialrequest.user;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.pse.sob.materialrequest.common.BusinessException;
import com.pse.sob.materialrequest.notification.TeacherWelcomeEmail;

@Service
class TeacherAccountService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwords;
    private final TeacherWelcomeEmail mail;

    TeacherAccountService(JdbcTemplate jdbc, PasswordEncoder passwords, TeacherWelcomeEmail mail) {
        this.jdbc = jdbc;
        this.passwords = passwords;
        this.mail = mail;
    }

    @Transactional
    long create(String fullName, String email) {
        if (!mail.available()) throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE,
                "ACCOUNT_EMAIL_UNAVAILABLE", "Account email delivery is not configured for direct delivery.");
        String normalized = email.strip().toLowerCase(Locale.ROOT);
        String temporaryPassword = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes());
        try {
            jdbc.update("""
                    INSERT INTO users (full_name, email, password_hash, role, active)
                    VALUES (?, ?, ?, 'TEACHER', TRUE)
                    """, fullName.strip(), normalized, passwords.encode(temporaryPassword));
        } catch (DuplicateKeyException error) {
            throw new BusinessException(HttpStatus.CONFLICT, "EMAIL_ALREADY_USED", "Email is already used.");
        }
        long id = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        try {
            mail.send(email.strip(), temporaryPassword);
        } catch (Exception error) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "ACCOUNT_EMAIL_FAILED",
                    "Account email could not be sent. Teacher was not created.");
        }
        return id;
    }

    private static byte[] randomBytes() {
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        return bytes;
    }
}
