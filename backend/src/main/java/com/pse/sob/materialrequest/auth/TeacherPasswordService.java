package com.pse.sob.materialrequest.auth;

import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.pse.sob.materialrequest.common.BusinessException;

@Service
class TeacherPasswordService {
    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwords;

    TeacherPasswordService(JdbcTemplate jdbc, PasswordEncoder passwords) {
        this.jdbc = jdbc;
        this.passwords = passwords;
    }

    @Transactional
    void change(String email, String current, String next, String confirmation) {
        if (!next.equals(confirmation)) throw invalid("New passwords do not match.");
        if (next.length() < 12 || next.getBytes(StandardCharsets.UTF_8).length > 72)
            throw invalid("Password must be at least 12 characters and at most 72 bytes.");
        var hashes = jdbc.query("SELECT password_hash FROM users WHERE email = ? AND role = 'TEACHER' AND active = TRUE FOR UPDATE",
                (row, index) -> row.getString(1), email);
        if (hashes.isEmpty() || !passwords.matches(current, hashes.getFirst()))
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_CURRENT_PASSWORD", "Current password is incorrect.");
        jdbc.update("UPDATE users SET password_hash = ?, must_change_password = FALSE, failed_login_attempts = 0, locked_until = NULL WHERE email = ? AND role = 'TEACHER'",
                passwords.encode(next), email);
    }

    private BusinessException invalid(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message);
    }
}
