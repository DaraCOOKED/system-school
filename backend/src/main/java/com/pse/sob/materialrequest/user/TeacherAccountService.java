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
    private final TeacherEmailPolicy policy;

    TeacherAccountService(JdbcTemplate jdbc, PasswordEncoder passwords, TeacherWelcomeEmail mail,
                          TeacherEmailPolicy policy) {
        this.jdbc = jdbc;
        this.passwords = passwords;
        this.mail = mail;
        this.policy = policy;
    }

    @Transactional
    long create(String fullName, String email) {
        checkDelivery(email);
        String normalized = email.strip().toLowerCase(Locale.ROOT);
        String temporaryPassword = temporaryPassword();
        try {
            jdbc.update("""
                    INSERT INTO users (full_name, email, password_hash, role, active, must_change_password)
                    VALUES (?, ?, ?, 'TEACHER', TRUE, TRUE)
                    """, fullName.strip(), normalized, passwords.encode(temporaryPassword));
        } catch (DuplicateKeyException error) {
            throw new BusinessException(HttpStatus.CONFLICT, "EMAIL_ALREADY_USED", "Email is already used.");
        }
        long id = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        send(fullName.strip(), email.strip(), temporaryPassword);
        return id;
    }

    @Transactional
    void resend(long id) {
        if (!mail.available()) throw unavailable();
        var rows = jdbc.query("""
                SELECT full_name, email FROM users WHERE id = ? AND role = 'TEACHER' AND active = TRUE AND deleted_at IS NULL FOR UPDATE
                """, (row, index) -> new TeacherIdentity(row.getString(1), row.getString(2)), id);
        if (rows.isEmpty()) throw new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Teacher not found.");
        TeacherIdentity teacher = rows.getFirst();
        checkDelivery(teacher.email());
        String temporaryPassword = temporaryPassword();
        jdbc.update("""
                UPDATE users SET password_hash = ?, must_change_password = TRUE,
                failed_login_attempts = 0, locked_until = NULL WHERE id = ? AND role = 'TEACHER'
                """, passwords.encode(temporaryPassword), id);
        send(teacher.name(), teacher.email(), temporaryPassword);
    }

    private void checkDelivery(String email) {
        if (!policy.allows(email)) throw new BusinessException(HttpStatus.BAD_REQUEST,
                "EMAIL_NOT_AUTHORIZED", "Teacher email is not authorized for this environment.");
        if (!mail.available()) throw unavailable();
    }

    private BusinessException unavailable() {
        return new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "ACCOUNT_EMAIL_UNAVAILABLE",
                "Account email delivery requires a configured SMTP or Resend provider.");
    }

    record TeacherIdentity(String name, String email) {}

    private void send(String name, String email, String password) {
        try {
            mail.send(name, email, password);
        } catch (Exception error) {
            throw new BusinessException(HttpStatus.BAD_GATEWAY, "ACCOUNT_EMAIL_FAILED",
                    "Email provider did not accept the credentials. No account change was saved.");
        }
    }

    private static String temporaryPassword() {
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
